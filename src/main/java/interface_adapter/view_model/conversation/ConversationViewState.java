package interface_adapter.view_model.conversation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import use_case.share.ConversationDto;
import use_case.share.MessageDto;

public record ConversationViewState(ConversationDto conversation, String errorMessage) {
    public static ConversationViewState empty() {
        return new ConversationViewState(null, null);
    }

    public boolean isEmpty() {
        return conversation == null || conversation.messages().isEmpty();
    }

    public ConversationViewState withError(String message) {
        return new ConversationViewState(conversation, message);
    }

    public ConversationViewState withConversation(ConversationDto loadedConversation) {
        return new ConversationViewState(loadedConversation, null);
    }

    /** precondition: a chat is opened */
    public ConversationViewState withNewMessage(MessageDto newMessage) {
        List<MessageDto> messageList = new ArrayList<>(conversation.messages());
        messageList.add(newMessage);
        ConversationDto updatedConversation = new ConversationDto(conversation.nodeId(), List.copyOf(messageList));
        return new ConversationViewState(updatedConversation, null);
    }

    public ConversationViewState withNewTurn(MessageDto question, MessageDto answer) {
        ConversationViewState state = withNewMessage(question);
        state = state.withNewMessage(answer);
        return state;
    }

    /** Clears the chat if its node was removed. */
    public ConversationViewState withoutNodes(Set<String> removedIds) {
        if (conversation != null && removedIds.contains(conversation.nodeId())) {
            return empty();
        }
        return this;
    }

}
