package use_case.share;

import java.util.List;

/**
 * A node's conversation, for the outer layers.
 *
 * @param nodeId   the id of the node it belongs to
 * @param messages the messages, oldest first
 */
public record ConversationDto(String nodeId, List<MessageDto> messages) {

}
