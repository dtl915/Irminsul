package data_access;

import java.util.ArrayList;
import java.util.List;

import entity.Message;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;

/**
 * The messages sent to the model for each kind of request.
 *
 * <p>Every system prompt starts with {@link #BASE}: who the student is, the
 * language (N9), and how to write markdown and math. Math uses {@code $...$}
 * and {@code $$...$$}, which commonmark leaves untouched; the view's KaTeX
 * auto-render must be set up for the same delimiters (Q16).
 */
final class LlmPrompts {

    /** The most prerequisites or children an expansion may have (C10). */
    private static final int MAX = OpenAiLlmGateway.MAX_NEIGHBOURS;

    /** The start of every system prompt. */
    static final String BASE = """
            You are the tutor in Irminsul, a study app where a student learns a topic \
            as a graph of concepts. The student is a university student who is new to the topic. \
            Write in English.

            Be accurate. If you aren't sure of a specific number, date or name, leave it out or \
            give it as an approximation; never guess one.

            Formatting:
            - Use Markdown.
            - Write math in LaTeX: inline math between single dollar signs, like $x^2$, \
            and display math between double dollar signs, like $$\\sum_{i=1}^{n} i$$.
            - Don't use \\( \\), \\[ \\] or HTML.
            - A dollar sign always starts or ends math, so write amounts of money with the word, \
            as in "20 dollars", never as "$20".
            """;

    /** Rules shared by every overview, whether from an expansion or a regeneration (C5, C12). */
    private static final String OVERVIEW_RULES = """
            a few paragraphs, at most about 400 words. Explain what the concept is, \
            why it matters and how it builds on what comes before it. Introduce the more specific \
            topics it leads to only briefly, since they are covered separately. Write about the \
            subject itself: don't mention the app, the graph, other overviews, or the words \
            "prerequisite" and "sub-concept", and don't announce what comes later, as in \
            "the topics that follow". Don't start with a heading: the title is already shown \
            above the overview.""";

    /** System prompt for an expansion (UC-1, UC-2). */
    static final String EXPANSION_SYSTEM = BASE + """

            Your task is to expand one concept of the graph. In the graph, a concept builds on its \
            prerequisites, and its sub-concepts build on it.

            Answer with one JSON object with exactly these keys:
            - "%s": a Markdown overview of the concept: %s
            - "%s": the titles of the concepts the student should understand first, that is, \
            more basic concepts this one builds on. Usually 3 to 5, at most %d, the most important \
            first. Even the first concept of a topic has prerequisites: what a student should know \
            before starting the topic.
            - "%s": the titles of the concept's sub-concepts, that is, more specific concepts, \
            parts or applications that build on it. Usually 3 to 5, at most %d, the most important \
            first. Use an empty list only if the concept can't usefully be broken down further.

            Rules for titles:
            - Each title is a short noun phrase that makes sense on its own, such as "Group homomorphism".
            - Each one is a concept worth studying on its own, about the size of one topic in a \
            course, not a basic term such as "Variables" or "Coefficients".
            - No numbering, explanations or Markdown in titles.
            - Never list the concept itself, or any concept listed as its prerequisites, its \
            sub-concepts or elsewhere in the topic, under any name: they are already in the graph.
            - The prerequisites of the concepts this one builds on already count as its \
            prerequisites, so list only the further ones it needs.
            - A concept is never both a prerequisite and a sub-concept.

            Example of the format:
            {"%s": "...", "%s": ["Sets", "Binary operations"], "%s": ["Subgroups", "Group homomorphisms"]}
            """.formatted(
                    ExpansionJsonParser.OVERVIEW, OVERVIEW_RULES,
                    ExpansionJsonParser.PREREQUISITES, MAX,
                    ExpansionJsonParser.CHILDREN, MAX,
                    ExpansionJsonParser.OVERVIEW, ExpansionJsonParser.PREREQUISITES,
                    ExpansionJsonParser.CHILDREN);

    /** System prompt for a regeneration (UC-4, C14 to C17). */
    static final String REGENERATION_SYSTEM = BASE + """

            Your task is to rewrite the overview of one concept of the graph so that it fits the \
            concept's current sub-concepts. Write %s

            Answer with the overview only, with no introduction such as "Here is the overview".
            """.formatted(OVERVIEW_RULES);

    /** System prompt for a follow-up question (UC-10); the concept is added after it. */
    static final String QUESTION_SYSTEM = BASE + """

            The student is studying the concept below and asks follow-up questions about it.

            How to answer:
            - Answer clearly and concisely. Go into more detail only when the student asks for it.
            - Before you write a worked example, check that its numbers work out as intended. \
            Never correct yourself in the middle of an answer: if an example doesn't work, \
            choose a different one before writing.
            - Relate the answer to this concept where it helps.
            - If the question is about another concept of the topic that would fit better elsewhere \
            in the graph, answer it briefly, then suggest adding it as a sub-concept or asking \
            about it on that concept's page.
            - If the question has nothing to do with the topic, say so in one sentence, without \
            answering it or linking it to the topic, then suggest one way to continue with this \
            concept.
            - Don't use headings. If the answer needs labels, use bold text.
            """;

    private LlmPrompts() {
    }

    /**
     * Messages asking for an expansion of a concept.
     *
     * @param context the topic, the concept, and its prerequisites and existing children
     * @return the messages, oldest first
     */
    static List<ChatMessage> expansion(ExpansionContext context) {
        String user = "Expand this concept.\n" + describe(context);
        return List.of(ChatMessage.system(EXPANSION_SYSTEM), ChatMessage.user(user));
    }

    /**
     * Messages asking again for an expansion that had too many prerequisites
     * or children (UC-1 4a). They repeat the first request, then the model's
     * answer, then ask for a shorter one. The overview may be rewritten too.
     *
     * @param context        the topic, the concept, and its prerequisites and existing children
     * @param previousResult the expansion that was too long
     * @return the messages, oldest first
     */
    static List<ChatMessage> reExpansion(ExpansionContext context, ExpansionResult previousResult) {
        List<ChatMessage> messages = new ArrayList<>(expansion(context));
        String previousAnswer = ExpansionJsonParser.toJson(previousResult);
        messages.add(ChatMessage.assistant(previousAnswer));

        int prereqCount = previousResult.prereqs().size();
        int childCount = previousResult.children().size();
        String request = "Your answer has " + prereqCount + " prerequisites and " + childCount
                + " sub-concepts, but at most " + MAX + " of each are allowed. "
                + "Answer again with the same JSON object, keeping only the most important ones. "
                + "You may revise the overview to match.";
        messages.add(ChatMessage.user(request));
        return messages;
    }

    /**
     * Messages asking for a new overview that fits the concept's current children.
     *
     * @param context the concept's title and its children's titles (C16)
     * @return the messages, oldest first
     */
    static List<ChatMessage> regeneration(ConceptContext context) {
        StringBuilder user = new StringBuilder();
        user.append("Write a new overview for this concept.\n");
        user.append("Concept: ").append(context.title()).append('\n');
        user.append(listLine("Its sub-concepts", context.relatedTitles()));
        return List.of(ChatMessage.system(REGENERATION_SYSTEM), ChatMessage.user(user.toString()));
    }

    /**
     * Messages asking a follow-up question about a concept.
     *
     * @param context  the concept's title and overview
     * @param history  the earlier messages of the conversation to send, oldest first
     * @param question the user's question
     * @return the messages, oldest first
     */
    static List<ChatMessage> question(ConceptContext context, List<Message> history, String question) {
        StringBuilder system = new StringBuilder(QUESTION_SYSTEM);
        system.append("\nConcept: ").append(context.title());
        String overview = context.overview();
        if (overview != null && !overview.isBlank()) {
            system.append("\nOverview of the concept:\n").append(overview);
        }

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(system.toString()));
        for (Message message : history) {
            messages.add(toChatMessage(message));
        }
        messages.add(ChatMessage.user(question));
        return messages;
    }

    /**
     * Writes out what the model is told about a concept to expand.
     *
     * @param context the concept's context
     * @return the description, one part per line
     */
    private static String describe(ExpansionContext context) {
        StringBuilder text = new StringBuilder();
        text.append("Topic: ").append(context.topicName()).append('\n');
        text.append("Concept to expand: ").append(context.title()).append('\n');
        text.append(listLine("Already listed as its prerequisites", context.prereqTitles()));
        text.append(listLine("Already listed as its sub-concepts", context.childTitles()));
        text.append(listLine("Elsewhere in the topic", context.otherTitles()));
        return text.toString();
    }

    /**
     * Writes one labelled line listing some titles.
     *
     * @param label  what the titles are
     * @param titles the titles, possibly empty
     * @return the line, ending with a newline; "(none)" if there are no titles
     */
    private static String listLine(String label, List<String> titles) {
        String list = "(none)";
        if (titles != null && !titles.isEmpty()) {
            list = String.join(", ", titles);
        }
        return label + ": " + list + "\n";
    }

    /**
     * Turns a saved conversation message into a chat message.
     *
     * @param message the saved message
     * @return the chat message with the same role and text
     */
    private static ChatMessage toChatMessage(Message message) {
        if (message.role() == Message.Role.USER) {
            return ChatMessage.user(message.content());
        }
        return ChatMessage.assistant(message.content());
    }
}
