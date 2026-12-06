package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Conversation;
import entity.Message;
import use_case.exceptions.RepositoryException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

class InMemoryConversationRepositoryTest {

    /** The repository under test. */
    private InMemoryConversationRepository repo;

    @BeforeEach
    void setUp() {
        repo = new InMemoryConversationRepository();
        repo.registerNodes(Set.of("n1", "n2")); // as if a topic with these nodes was saved
    }

    private static Message message(Message.Role role, String content, long millis) {
        return new Message(role, content, Instant.ofEpochMilli(millis));
    }

    private List<String> contents(String nodeId) {
        List<String> result = new ArrayList<>();
        for (Message m : repo.loadConversation(nodeId).getMessages()) {
            result.add(m.content());
        }
        return result;
    }

    // ---------- loading ----------

    @Test
    void nodeWithoutMessagesGivesEmptyConversation() {
        Conversation chat = repo.loadConversation("n1");

        assertNotNull(chat);
        assertTrue(chat.isEmpty());
        assertEquals("n1", chat.getNodeId());
    }

    @Test
    void loadedConversationIsACopy() {
        Conversation chat = repo.loadConversation("n1");
        chat.addMessage(Message.Role.USER, "not stored", Instant.ofEpochMilli(1)); // not appended

        assertTrue(repo.loadConversation("n1").isEmpty());
    }

    @Test
    void appendedMessageComesBackUnchanged() {
        Message sent = message(Message.Role.USER, "What is recursion?", 1);
        repo.appendMessage("n1", sent);

        assertEquals(List.of(sent), repo.loadConversation("n1").getMessages());
    }

    @Test
    void messagesComeBackOldestFirst() {
        repo.appendMessage("n1", message(Message.Role.USER, "first", 1));
        repo.appendMessage("n1", message(Message.Role.ASSISTANT, "second", 2));
        repo.appendMessage("n1", message(Message.Role.USER, "third", 3));

        assertEquals(List.of("first", "second", "third"), contents("n1"));
    }

    @Test
    void appendingWithNullThrows() {
        assertThrows(RepositoryException.class,
                () -> repo.appendMessage(null, message(Message.Role.USER, "hi", 1)));
        assertThrows(RepositoryException.class,
                () -> repo.appendMessage("n1", null));
    }

    @Test
    void appendingToUnknownNodeThrows() {
        assertThrows(RepositoryException.class,
                () -> repo.appendMessage("never-saved", message(Message.Role.USER, "hi", 1)));
    }

    @Test
    void deleteConversationsRemovesOnlyTheGivenNodes() {
        repo.appendMessage("n1", message(Message.Role.USER, "delete me", 1));
        repo.appendMessage("n2", message(Message.Role.USER, "keep me", 2));

        repo.deleteConversations(Set.of("n1"));

        assertTrue(repo.loadConversation("n1").isEmpty());
        assertEquals(List.of("keep me"), contents("n2"));
    }

    @Test
    void appendingToDeletedNodeThrows() {
        repo.deleteConversations(Set.of("n1"));

        assertThrows(RepositoryException.class,
                () -> repo.appendMessage("n1", message(Message.Role.USER, "too late", 1)));
    }
}
