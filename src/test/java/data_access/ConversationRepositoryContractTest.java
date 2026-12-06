package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Conversation;
import entity.Message;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import use_case.exceptions.RepositoryException;

/** Behaviour every ConversationRepository must have. */
abstract class ConversationRepositoryContractTest extends RepositoryContract {

    @BeforeEach
    void saveSampleTopic() {
        topics().save(sampleTopic("Recursion"));     // messages need saved nodes
    }

    private static Message message(Message.Role role, String content, long millis) {
        return new Message(role, content, Instant.ofEpochMilli(millis));
    }

    private List<String> contents(String nodeId) {
        return conversations().loadConversation(nodeId).getMessages().stream().map(Message::content).toList();
    }

    @Test
    void nodeWithoutMessagesGivesAnEmptyConversation() {
        Conversation chat = conversations().loadConversation(root().getId());

        assertTrue(chat.isEmpty());
        assertEquals(root().getId(), chat.getNodeId());
    }

    @Test
    void appendedMessageComesBackUnchanged() {
        Message sent = message(Message.Role.ASSISTANT, "A function calling itself.", 42);

        conversations().appendMessage(root().getId(), sent);

        assertEquals(List.of(sent), conversations().loadConversation(root().getId()).getMessages());
    }

    @Test
    void messagesComeBackInAppendOrderEvenWithOutOfOrderTimes() {
        conversations().appendMessage(root().getId(), message(Message.Role.USER, "first", 5));
        conversations().appendMessage(root().getId(), message(Message.Role.ASSISTANT, "second", 3));

        assertEquals(List.of("first", "second"), contents(root().getId()));
    }

    @Test
    void conversationsAreSeparatePerNode() {
        conversations().appendMessage(root().getId(), message(Message.Role.USER, "for root", 1));
        conversations().appendMessage(child().getId(), message(Message.Role.USER, "for child", 2));

        assertEquals(List.of("for root"), contents(root().getId()));
        assertEquals(List.of("for child"), contents(child().getId()));
    }

    @Test
    void loadedConversationIsACopy() {
        Conversation chat = conversations().loadConversation(root().getId());
        chat.addMessage(Message.Role.USER, "not stored", Instant.ofEpochMilli(1));   // not appended

        assertTrue(conversations().loadConversation(root().getId()).isEmpty());
    }

    @Test
    void appendingWithNullThrows() {
        assertThrows(RepositoryException.class,
                () -> conversations().appendMessage(null, message(Message.Role.USER, "hi", 1)));
        assertThrows(RepositoryException.class,
                () -> conversations().appendMessage(root().getId(), null));
    }

    @Test
    void appendingToAnUnknownNodeThrows() {
        assertThrows(RepositoryException.class,
                () -> conversations().appendMessage("no-such-node", message(Message.Role.USER, "hi", 1)));
    }

    @Test
    void appendingToADeletedNodeThrows() {
        topics().deleteNodes(Set.of(child().getId(), grandchild().getId()));

        assertThrows(RepositoryException.class,
                () -> conversations().appendMessage(child().getId(), message(Message.Role.USER, "too late", 1)));
    }
}
