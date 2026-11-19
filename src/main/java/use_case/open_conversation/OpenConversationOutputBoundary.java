package use_case.open_conversation;

/**
 * Output boundary of use case UC-9, "Open a Node Conversation (Load History)", implemented by the presenter.
 * The use case opens the conversation attached to a node.
 */
public interface OpenConversationOutputBoundary {

    /**
     * Presents the result when the conversation was loaded.
     *
     * @param outputData the node's conversation, with its messages oldest first
     */
    void prepareSuccessView(OpenConversationOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
