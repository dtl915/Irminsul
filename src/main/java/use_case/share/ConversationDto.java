package use_case.share;

import java.util.List;

public record ConversationDto(String nodeId, List<MessageDto> messages) {

}
