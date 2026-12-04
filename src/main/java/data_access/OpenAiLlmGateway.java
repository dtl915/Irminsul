package data_access;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import entity.Conversation;
import entity.Message;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;
import use_case.gateway.SettingsGateway;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.ContextBuilder;

/**
 * {@link LLMGateway} backed by an OpenAI-compatible chat API.
 *
 * <p>The interactors call one method per request. This class builds what the
 * model is told about the node, asks again when an expansion is too long
 * (UC-1 4a) and cleans up the titles the model returns, so that the
 * interactors don't have to.
 *
 * <p>Failures are handled in two places (N6). The {@link ChatClient} retries
 * when the service can't be reached, times out or is busy. This class asks
 * once more when the model answers with nothing, or with JSON it can't read.
 * If that still fails, it throws {@link LLMException}.
 */
public class OpenAiLlmGateway implements LLMGateway {

    /** The most prerequisites or children an expansion should have (C10). */
    static final int MAX_NEIGHBOURS = 5;
    /** How many times to ask when the model's answer is empty or malformed. */
    static final int MAX_ATTEMPTS = 2;
    /**
     * How many characters of earlier conversation are sent with a question:
     * about 6,000 tokens of English, or up to about 24,000 of Chinese. This is
     * the last several questions and answers, and leaves room in the context
     * window of any model the team expects to use.
     */
    static final int HISTORY_CHARACTER_LIMIT = 24_000;

    private final ChatClient chat;
    private final ContextBuilder expansionContextBuilder;

    /**
     * Creates the gateway that the app uses. A node is expanded from its
     * title and child titles.
     *
     * @param settingsGateway where the provider settings are read from
     */
    public OpenAiLlmGateway(SettingsGateway settingsGateway) {
        this(new OpenAiChatClient(settingsGateway), new ChildTitlesContextBuilder());
    }

    /**
     * Creates the gateway.
     *
     * @param chat                    sends the requests to the model
     * @param expansionContextBuilder builds what the model is told about a node to expand
     */
    public OpenAiLlmGateway(ChatClient chat, ContextBuilder expansionContextBuilder) {
        this.chat = chat;
        this.expansionContextBuilder = expansionContextBuilder;
    }

    /**
     * Expands a node. If the first expansion has more than
     * {@value #MAX_NEIGHBOURS} prerequisites or children, asks once more for a
     * shorter one (UC-1 4a).
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node to expand
     * @return the expansion, with cleaned-up titles
     * @throws LLMException             if the request fails or returns no overview
     * @throws MissingSettingsException if no provider is configured
     */
    @Override
    public ExpansionResult expand(Topic topic, String nodeId) {
        ConceptContext context = expansionContextBuilder.build(topic, nodeId);
        ExpansionResult raw = requestExpansion(context);
        if (!hasOverview(raw)) {
            throw new LLMException("The model returned no overview", null);
        }

        ExpansionResult first = cleaned(raw);
        if (!isTooLong(first)) {
            return first;
        }
        return requestShorterExpansion(context, first);
    }

    /**
     * Asks the model once for an expansion with at most
     * {@value #MAX_NEIGHBOURS} prerequisites and children (UC-1 4a). The
     * revised result is accepted as is, even if it is still too long. If the
     * second request fails or returns no overview, the first expansion is
     * used instead.
     *
     * @param context what the model was told about the node
     * @param tooLong the first expansion, which had too many nodes
     * @return the expansion to use, with cleaned-up titles
     */
    private ExpansionResult requestShorterExpansion(ConceptContext context, ExpansionResult tooLong) {
        ExpansionResult revised;
        try {
            revised = requestReExpansion(context, tooLong);
        } catch (LLMException | MissingSettingsException e) {
            return tooLong;
        }

        if (!hasOverview(revised)) {
            return tooLong;
        }
        return cleaned(revised);
    }

    /**
     * Sends one expansion request to the model.
     *
     * @param context what the model needs to know about the node
     * @return the model's expansion, as parsed, possibly with blank titles
     * @throws LLMException             if the service still fails after retries,
     *                                  or the answer is still empty or malformed
     * @throws MissingSettingsException if no provider is configured
     */
    protected ExpansionResult requestExpansion(ConceptContext context) {
        List<ChatMessage> messages = LlmPrompts.expansion(context);
        return requestExpansionWith(messages);
    }

    /**
     * Sends one request asking for a shorter version of an expansion, with at
     * most {@value #MAX_NEIGHBOURS} prerequisites and children.
     *
     * @param context        what the model needs to know about the node
     * @param previousResult the expansion that had too many nodes
     * @return the model's revised expansion, as parsed, possibly with blank titles
     * @throws LLMException             if the service still fails after retries,
     *                                  or the answer is still empty or malformed
     * @throws MissingSettingsException if no provider is configured
     */
    protected ExpansionResult requestReExpansion(ConceptContext context, ExpansionResult previousResult) {
        List<ChatMessage> messages = LlmPrompts.reExpansion(context, previousResult);
        return requestExpansionWith(messages);
    }

    /**
     * A new overview for the concept, consistent with its current child nodes
     * (UC-4).
     *
     * @param context the concept's title and its children's titles
     * @return the new overview, in markdown, never blank
     * @throws LLMException             if the service still fails after retries,
     *                                  or the answer is still empty
     * @throws MissingSettingsException if no provider is configured
     */
    @Override
    public String regenerate(ConceptContext context) {
        List<ChatMessage> messages = LlmPrompts.regeneration(context);
        return requestText(messages);
    }

    /**
     * Answers a follow-up question about the concept (UC-10). Only the most
     * recent messages of the conversation are sent, up to
     * {@value #HISTORY_CHARACTER_LIMIT} characters.
     *
     * @param context      the concept's title and overview
     * @param conversation the concept's conversation so far, without the question
     * @param question     the user's question
     * @return the answer, in markdown, never blank
     * @throws LLMException             if the service still fails after retries,
     *                                  or the answer is still empty
     * @throws MissingSettingsException if no provider is configured
     */
    @Override
    public String askQuestion(ConceptContext context, Conversation conversation, String question) {
        List<Message> history = recentMessages(conversation.getMessages());
        List<ChatMessage> messages = LlmPrompts.question(context, history, question);
        return requestText(messages);
    }

    /**
     * Sends an expansion request in JSON mode and parses the answer. If the
     * answer is empty or malformed, asks again, up to {@value #MAX_ATTEMPTS}
     * times in all.
     *
     * @param messages the request
     * @return the parsed expansion
     * @throws LLMException             if the service fails, or no answer could be read
     * @throws MissingSettingsException if no provider is configured
     */
    private ExpansionResult requestExpansionWith(List<ChatMessage> messages) {
        InvalidAnswerException lastProblem = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String content = chat.complete(messages, true);
            try {
                return ExpansionJsonParser.parse(content);
            } catch (InvalidAnswerException e) {
                lastProblem = e;
            }
        }
        throw unusableAnswer(lastProblem);
    }

    /**
     * Sends a request for plain text. If the answer is empty, asks again, up
     * to {@value #MAX_ATTEMPTS} times in all.
     *
     * @param messages the request
     * @return the answer, stripped, never blank
     * @throws LLMException             if the service fails, or every answer was empty
     * @throws MissingSettingsException if no provider is configured
     */
    private String requestText(List<ChatMessage> messages) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String content = chat.complete(messages, false);
            if (content != null && !content.isBlank()) {
                return content.strip();
            }
        }
        InvalidAnswerException problem = new InvalidAnswerException("The answer is empty");
        throw unusableAnswer(problem);
    }

    /**
     * Makes the exception thrown when the model kept answering with
     * something that can't be used.
     *
     * @param problem what was wrong with the last answer
     * @return the exception to throw
     */
    private static LLMException unusableAnswer(InvalidAnswerException problem) {
        String message = "The model's answer couldn't be used after " + MAX_ATTEMPTS
                + " attempts: " + problem.getMessage();
        return new LLMException(message, problem);
    }

    /**
     * Picks the most recent messages of a conversation that fit in
     * {@value #HISTORY_CHARACTER_LIMIT} characters. If the oldest message
     * kept is an answer, it is dropped too, so the history starts with a
     * question.
     *
     * @param messages the whole conversation, oldest first
     * @return the messages to send, oldest first
     */
    static List<Message> recentMessages(List<Message> messages) {
        List<Message> kept = new ArrayList<>();
        int characters = 0;
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message message = messages.get(i);
            characters += message.content().length();
            if (characters > HISTORY_CHARACTER_LIMIT) {
                break;
            }
            kept.add(message);
        }
        Collections.reverse(kept);

        boolean startsWithAnswer = !kept.isEmpty() && kept.get(0).role() == Message.Role.ASSISTANT;
        if (startsWithAnswer) {
            kept.remove(0);
        }
        return kept;
    }

    /**
     * Tells whether the model returned an expansion with an overview.
     *
     * @param expansion the model's result, possibly null
     * @return true if it has a non-blank overview
     */
    private static boolean hasOverview(ExpansionResult expansion) {
        if (expansion == null) {
            return false;
        }
        String overview = expansion.overview();
        return overview != null && !overview.isBlank();
    }

    /**
     * Tells whether an expansion has more prerequisites or children than
     * allowed (C10).
     *
     * @param expansion an expansion with cleaned-up titles
     * @return true if either list is longer than {@value #MAX_NEIGHBOURS}
     */
    private static boolean isTooLong(ExpansionResult expansion) {
        int prereqCount = expansion.prereqs().size();
        int childCount = expansion.children().size();
        return prereqCount > MAX_NEIGHBOURS || childCount > MAX_NEIGHBOURS;
    }

    /**
     * Cleans up the titles of an expansion.
     *
     * @param expansion the model's result, with an overview
     * @return the same overview with only the usable titles
     */
    private static ExpansionResult cleaned(ExpansionResult expansion) {
        List<String> prereqs = titlesOf(expansion.prereqs());
        List<String> children = titlesOf(expansion.children());
        return new ExpansionResult(expansion.overview(), prereqs, children);
    }

    /**
     * Cleans up a list of titles from the model: drops null and blank titles
     * and strips the rest.
     *
     * @param titles the titles, possibly null
     * @return the usable titles, in the same order
     */
    private static List<String> titlesOf(List<String> titles) {
        if (titles == null) {
            return List.of();
        }
        return titles.stream()
                .filter(title -> title != null && !title.isBlank())
                .map(String::strip)
                .toList();
    }
}
