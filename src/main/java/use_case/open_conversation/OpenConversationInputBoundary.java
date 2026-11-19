package use_case.open_conversation;

/**
 * Input boundary of use case UC-9, "Open a Node Conversation (Load History)", called by the controller.
 * The use case opens the conversation attached to a node.
 */
public interface OpenConversationInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node whose conversation to open
     */
    void execute(OpenConversationInputData inputData);
}
