package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class MessageTest {

    @Test
    void holdsValues() {
        Message m = new Message(Message.Role.USER, "hi", Instant.EPOCH);
        assertEquals(Message.Role.USER, m.role());
        assertEquals("hi", m.content());
        assertEquals(Instant.EPOCH, m.timestamp());
    }

    @Test
    void rejectsNullRole() {
        assertThrows(IllegalArgumentException.class, () -> new Message(null, "hi", Instant.EPOCH));
    }

    @Test
    void rejectsNullContent() {
        assertThrows(IllegalArgumentException.class, () -> new Message(Message.Role.USER, null, Instant.EPOCH));
    }

    @Test
    void rejectsBlankContent() {
        assertThrows(IllegalArgumentException.class, () -> new Message(Message.Role.USER, "  ", Instant.EPOCH));
    }

    @Test
    void rejectsNullTimestamp() {
        assertThrows(IllegalArgumentException.class, () -> new Message(Message.Role.ASSISTANT, "hi", null));
    }

    @Test
    void roleNamesMatchApi() {
        assertEquals("USER", Message.Role.USER.name());
        assertEquals("ASSISTANT", Message.Role.ASSISTANT.name());
    }
}
