package interface_adapter.view_model.conversation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import use_case.share.ConversationDto;
import use_case.share.MessageDto;

class ConversationViewStateTest {

    /** The user's question. */
    private static final MessageDto Q = new MessageDto("USER", "q", Instant.EPOCH);
    /** The assistant's answer, a second later. */
    private static final MessageDto A = new MessageDto("ASSISTANT", "a", Instant.EPOCH.plusSeconds(1));

    private static ConversationViewState loaded(MessageDto... messages) {
        return ConversationViewState.empty().withConversation(new ConversationDto("n1", List.of(messages)));
    }

    @Test
    void emptyHasNothing() {
        ConversationViewState s = ConversationViewState.empty();
        assertNull(s.conversation());
        assertNull(s.errorMessage());
        assertTrue(s.isEmpty());
    }

    @Test
    void isEmptyWhenConversationHasNoMessages() {
        assertTrue(loaded().isEmpty());
    }

    @Test
    void isNotEmptyWhenConversationHasMessages() {
        assertFalse(loaded(Q).isEmpty());
    }

    @Test
    void withConversationClearsError() {
        ConversationViewState s = ConversationViewState.empty().withError("x")
                .withConversation(new ConversationDto("n1", List.of()));
        assertNull(s.errorMessage());
        assertEquals("n1", s.conversation().nodeId());
    }

    @Test
    void withErrorKeepsConversation() {
        ConversationViewState s = loaded(Q).withError("bad");
        assertEquals("bad", s.errorMessage());
        assertEquals(List.of(Q), s.conversation().messages());
    }

    @Test
    void withNewMessageAppendsAndClearsError() {
        ConversationViewState s = loaded(Q).withError("bad").withNewMessage(A);
        assertEquals(List.of(Q, A), s.conversation().messages());
        assertEquals("n1", s.conversation().nodeId());
        assertNull(s.errorMessage());
    }

    @Test
    void withNewMessageDoesNotMutateOriginalAndIsImmutable() {
        ConversationViewState original = loaded(Q);
        ConversationViewState next = original.withNewMessage(A);

        assertEquals(List.of(Q), original.conversation().messages());
        assertThrows(UnsupportedOperationException.class, () -> next.conversation().messages().add(Q));
    }

    @Test
    void withNewTurnAppendsQuestionThenAnswer() {
        ConversationViewState s = loaded().withNewTurn(Q, A);
        assertEquals(List.of(Q, A), s.conversation().messages());
    }

    @Test
    void withoutNodesClearsWhenShownNodeRemoved() {
        assertEquals(ConversationViewState.empty(), loaded(Q).withoutNodes(Set.of("n1", "n2")));
    }

    @Test
    void withoutNodesKeepsStateWhenOtherNodesRemoved() {
        ConversationViewState s = loaded(Q);
        assertSame(s, s.withoutNodes(Set.of("n2")));
    }

    @Test
    void withoutNodesOnEmptyStateKeepsIt() {
        ConversationViewState s = ConversationViewState.empty();
        assertSame(s, s.withoutNodes(Set.of("n1")));
    }

    @Test
    void viewModelStartsEmptyWithViewName() {
        ConversationViewModel vm = new ConversationViewModel();
        assertEquals("conversation", vm.getViewName());
        assertEquals(ConversationViewState.empty(), vm.getState());
    }
}
