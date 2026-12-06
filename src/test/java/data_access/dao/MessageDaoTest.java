package data_access.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Message;
import entity.Topic;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;


class MessageDaoTest extends DaoTestBase {

    /** The topic's root. */
    private ConceptNode root;
    /** The root's child. */
    private ConceptNode child;

    @BeforeEach
    void saveTopic() throws SQLException {
        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        Topic topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        insertTopic(topic, 1);
    }

    private static Message message(Message.Role role, String content, long millis) {
        return new Message(role, content, Instant.ofEpochMilli(millis));
    }

    @Test
    void appendThenGetRoundTripsEveryField() throws SQLException {
        Message sent = message(Message.Role.ASSISTANT, "A function calling itself.", 42);

        messageDao().appendMessage(conn(), root.getId(), sent);

        assertEquals(List.of(sent), messageDao().getMessagesByNode(conn(), root.getId()));
    }

    @Test
    void messagesComeBackInAppendOrderEvenWithOutOfOrderTimes() throws SQLException {
        messageDao().appendMessage(conn(), root.getId(), message(Message.Role.USER, "first", 5));
        messageDao().appendMessage(conn(), root.getId(), message(Message.Role.ASSISTANT, "second", 3));

        assertEquals(List.of("first", "second"),
                messageDao().getMessagesByNode(conn(), root.getId()).stream().map(Message::content).toList());
    }

    @Test
    void conversationsAreSeparatePerNode() throws SQLException {
        messageDao().appendMessage(conn(), root.getId(), message(Message.Role.USER, "for root", 1));
        messageDao().appendMessage(conn(), child.getId(), message(Message.Role.USER, "for child", 2));

        assertEquals(1, messageDao().getMessagesByNode(conn(), root.getId()).size());
        assertEquals("for child", messageDao().getMessagesByNode(conn(), child.getId()).get(0).content());
    }

    @Test
    void nodeWithoutMessagesGivesEmptyList() throws SQLException {
        assertTrue(messageDao().getMessagesByNode(conn(), child.getId()).isEmpty());
    }

    @Test
    void appendingToAMissingNodeFails() {
        assertThrows(SQLException.class,
                () -> messageDao().appendMessage(conn(), "no-such-node", message(Message.Role.USER, "hi", 1)));
    }

    @Test
    void countMessagesByNodeCountsOnlyThatNode() throws SQLException {
        messageDao().appendMessage(conn(), root.getId(), message(Message.Role.USER, "a", 1));
        messageDao().appendMessage(conn(), root.getId(), message(Message.Role.ASSISTANT, "b", 2));
        messageDao().appendMessage(conn(), child.getId(), message(Message.Role.USER, "c", 3));

        assertEquals(2, messageDao().countMessagesByNode(conn(), root.getId()));
        assertEquals(0, messageDao().countMessagesByNode(conn(), "no-such-node"));
    }
}
