package use_case.open_conversation;

import use_case.share.ConversationDto;

/**
 * Output of use case UC-9, "Open a Node Conversation (Load History)": the result of the opened conversation.
 *
 * @param conversation the node's conversation
 */
public record OpenConversationOutputData(ConversationDto conversation) {

}
