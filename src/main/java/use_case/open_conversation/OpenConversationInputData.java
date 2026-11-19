package use_case.open_conversation;

/**
 * Input of use case UC-9, "Open a Node Conversation (Load History)": what is needed when it opens a conversation.
 *
 * @param nodeId the id of the node whose conversation to open
 */
public record OpenConversationInputData(String nodeId) {

}
