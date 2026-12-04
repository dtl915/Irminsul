package data_access;

/**
 * One message sent to the chat model.
 *
 * @param role    who the message is from
 * @param content the text of the message
 */
public record ChatMessage(Role role, String content) {

    /** Who a message is from, as the chat API names them. */
    public enum Role {
        /** Instructions for the model. */
        SYSTEM,
        /** The user's side of the conversation. */
        USER,
        /** The model's earlier answers. */
        ASSISTANT
    }

    /**
     * Makes a system message.
     *
     * @param content the instructions
     * @return the message
     */
    public static ChatMessage system(String content) {
        return new ChatMessage(Role.SYSTEM, content);
    }

    /**
     * Makes a user message.
     *
     * @param content the text
     * @return the message
     */
    public static ChatMessage user(String content) {
        return new ChatMessage(Role.USER, content);
    }

    /**
     * Makes an assistant message.
     *
     * @param content the text
     * @return the message
     */
    public static ChatMessage assistant(String content) {
        return new ChatMessage(Role.ASSISTANT, content);
    }
}
