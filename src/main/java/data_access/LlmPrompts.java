package data_access;

import java.util.ArrayList;
import java.util.List;

import entity.Message;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;

/**
 * The messages sent to the model for each kind of request.
 *
 * <p>TODO(prompts): the wording here is a placeholder so that the gateway
 * works end to end. The real prompts are still to be decided together (C3).
 * Whatever they say, the expansion prompts must mention JSON (OpenAI's JSON
 * mode requires it) and ask for the keys in {@link ExpansionJsonParser}.
 */
final class LlmPrompts {

    private LlmPrompts() {
    }

    /**
     * Messages asking for an expansion of a concept: an overview, up to
     * {@value OpenAiLlmGateway#MAX_NEIGHBOURS} prerequisites and up to
     * {@value OpenAiLlmGateway#MAX_NEIGHBOURS} children (C10).
     *
     * @param context what the model is told about the concept
     * @return the messages, oldest first
     */
    static List<ChatMessage> expansion(ConceptContext context) {
        String system = "You help a student learn a topic as a graph of concepts. "
                + "Answer with a JSON object with the keys \"" + ExpansionJsonParser.OVERVIEW + "\" "
                + "(a short markdown overview of the concept), \"" + ExpansionJsonParser.PREREQUISITES + "\" "
                + "(titles of at most " + OpenAiLlmGateway.MAX_NEIGHBOURS + " concepts to know first) and \""
                + ExpansionJsonParser.CHILDREN + "\" (titles of at most " + OpenAiLlmGateway.MAX_NEIGHBOURS
                + " sub-concepts, or an empty list if there are none).";
        String user = "Expand this concept.\n" + describe(context);
        return List.of(ChatMessage.system(system), ChatMessage.user(user));
    }

    /**
     * Messages asking again for an expansion that had too many prerequisites
     * or children (UC-1 4a). They repeat the first request, then the model's
     * answer, then ask for a shorter one.
     *
     * @param context        what the model is told about the concept
     * @param previousResult the expansion that was too long
     * @return the messages, oldest first
     */
    static List<ChatMessage> reExpansion(ConceptContext context, ExpansionResult previousResult) {
        List<ChatMessage> messages = new ArrayList<>(expansion(context));

        String previousAnswer = "Prerequisites: " + previousResult.prereqs()
                + "\nChildren: " + previousResult.children();
        messages.add(ChatMessage.assistant(previousAnswer));

        String request = "That is too many. Give the same JSON object again with at most "
                + OpenAiLlmGateway.MAX_NEIGHBOURS + " prerequisites and at most "
                + OpenAiLlmGateway.MAX_NEIGHBOURS + " children, keeping the most important ones.";
        messages.add(ChatMessage.user(request));
        return messages;
    }

    /**
     * Messages asking for a new overview that matches the concept's current
     * children (C14 to C17).
     *
     * @param context the concept's title and its children's titles
     * @return the messages, oldest first
     */
    static List<ChatMessage> regeneration(ConceptContext context) {
        String system = "You help a student learn a topic as a graph of concepts. "
                + "Write a short markdown overview of the concept that fits its sub-concepts. "
                + "Answer with the overview only.";
        String user = "Write a new overview for this concept.\n" + describe(context);
        return List.of(ChatMessage.system(system), ChatMessage.user(user));
    }

    /**
     * Messages asking a follow-up question about a concept (UC-10).
     *
     * @param context  the concept's title and overview
     * @param history  the earlier messages of the conversation to send, oldest first
     * @param question the user's question
     * @return the messages, oldest first
     */
    static List<ChatMessage> question(ConceptContext context, List<Message> history, String question) {
        String system = "You help a student learn a topic as a graph of concepts. "
                + "Answer the student's questions about this concept in markdown.\n" + describe(context);

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(system));
        for (Message message : history) {
            messages.add(toChatMessage(message));
        }
        messages.add(ChatMessage.user(question));
        return messages;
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

    /**
     * Writes out what the model is told about a concept. Empty parts are left out.
     *
     * @param context the concept's context
     * @return the description, one part per line
     */
    private static String describe(ConceptContext context) {
        StringBuilder text = new StringBuilder();
        text.append("Concept: ").append(context.title());

        String overview = context.overview();
        if (overview != null && !overview.isBlank()) {
            text.append("\nOverview: ").append(overview);
        }

        List<String> related = context.relatedTitles();
        if (related != null && !related.isEmpty()) {
            text.append("\nSub-concepts: ").append(String.join(", ", related));
        }
        return text.toString();
    }
}
