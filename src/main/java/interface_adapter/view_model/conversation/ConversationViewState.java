package interface_adapter.view_model.conversation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import use_case.share.ConversationDto;
import use_case.share.MessageDto;

/**
 * What the conversation panel shows.
 *
 * @param conversation the opened conversation, or null if none is open
 * @param errorMessage the error to show, or null if there is none
 */
public record ConversationViewState(ConversationDto conversation, String errorMessage) {
    /**
     * Returns the state with no conversation open and no error.
     *
     * @return the empty state
     */
    public static ConversationViewState empty() {
        return new ConversationViewState(null, null);
    }

    /**
     * Tells whether there is nothing to show.
     *
     * @return true if no conversation is open or it has no messages
     */
    public boolean isEmpty() {
        return conversation == null || conversation.messages().isEmpty();
    }

    /**
     * Returns this state with an error.
     *
     * @param message the error to show
     * @return the new error state
     */
    public ConversationViewState withError(String message) {
        return new ConversationViewState(conversation, message);
    }

    /**
     * Returns the state showing a newly loaded conversation and no error.
     *
     * @param loadedConversation the conversation to show
     * @return the new state with loaded conversation
     */
    public ConversationViewState withConversation(ConversationDto loadedConversation) {
        return new ConversationViewState(loadedConversation, null);
    }

    /**
     * Returns this state with one more message at the end.
     * Precondition: a conversation is open.
     *
     * @param newMessage the message to append
     * @return the new state
     */
    public ConversationViewState withNewMessage(MessageDto newMessage) {
        List<MessageDto> messageList = new ArrayList<>(conversation.messages());
        messageList.add(newMessage);
        ConversationDto updatedConversation = new ConversationDto(conversation.nodeId(), List.copyOf(messageList));
        return new ConversationViewState(updatedConversation, null);
    }

    /**
     * Returns this state with a question and its answer appended.
     * Precondition: a conversation is open.
     *
     * @param question the user's question
     * @param answer   the answer to it
     * @return the new state
     */
    public ConversationViewState withNewTurn(MessageDto question, MessageDto answer) {
        ConversationViewState state = withNewMessage(question);
        state = state.withNewMessage(answer);
        return state;
    }

    /**
     * Clears the conversation if its node was removed.
     *
     * @param removedIds the ids of the removed nodes
     * @return the new state
     */
    public ConversationViewState withoutNodes(Set<String> removedIds) {
        if (conversation != null && removedIds.contains(conversation.nodeId())) {
            return empty();
        }
        return this;
    }

}
