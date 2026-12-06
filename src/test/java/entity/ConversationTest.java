package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ConversationTest {

    /** The user's question. */
    private static final Message M1 = new Message(Message.Role.USER, "q", Instant.EPOCH);
    /** The assistant's answer, a second later. */
    private static final Message M2 = new Message(Message.Role.ASSISTANT, "a", Instant.EPOCH.plusSeconds(1));

    @Test
    void newConversationIsEmpty() {
        Conversation c = new Conversation("n1");
        assertEquals("n1", c.getNodeId());
        assertTrue(c.isEmpty());
        assertEquals(List.of(), c.getMessages());
    }

    @Test
    void constructorRejectsNullNodeId() {
        assertThrows(IllegalArgumentException.class, () -> new Conversation(null));
        assertThrows(IllegalArgumentException.class, () -> new Conversation(null, List.of()));
    }

    @Test
    void constructorWithMessagesKeepsOrder() {
        Conversation c = new Conversation("n1", List.of(M1, M2));
        assertEquals(List.of(M1, M2), c.getMessages());
        assertFalse(c.isEmpty());
    }

    @Test
    void constructorCopiesGivenList() {
        List<Message> source = new ArrayList<>(List.of(M1));
        Conversation c = new Conversation("n1", source);
        source.add(M2);
        assertEquals(List.of(M1), c.getMessages());
    }

    @Test
    void addMessageAppends() {
        Conversation c = new Conversation("n1");
        c.addMessage(Message.Role.USER, "q", Instant.EPOCH);
        c.addMessage(Message.Role.ASSISTANT, "a", Instant.EPOCH.plusSeconds(1));
        assertEquals(List.of(M1, M2), c.getMessages());
    }

    @Test
    void addMessageRejectsNullFields() {
        Conversation c = new Conversation("n1");
        assertThrows(IllegalArgumentException.class, () -> c.addMessage(null, "q", Instant.EPOCH));
        assertThrows(IllegalArgumentException.class, () -> c.addMessage(Message.Role.USER, null, Instant.EPOCH));
        assertThrows(IllegalArgumentException.class, () -> c.addMessage(Message.Role.USER, "q", null));
        assertTrue(c.isEmpty());
    }

    @Test
    void getMessagesReturnsImmutableCopy() {
        Conversation c = new Conversation("n1");
        assertThrows(UnsupportedOperationException.class, () -> c.getMessages().add(M1));
    }

    @Test
    void conversationBuiltFromMessagesCanBeAppendedTo() {
        Conversation c = new Conversation("n1", List.of(M1));
        c.addMessage(Message.Role.ASSISTANT, "a", Instant.EPOCH.plusSeconds(1));
        assertEquals(List.of(M1, M2), c.getMessages());
    }
}
