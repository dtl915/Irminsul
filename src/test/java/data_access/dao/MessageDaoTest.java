package data_access.dao;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import entity.ConceptNode;
import entity.Message;
import entity.Topic;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;


class MessageDaoTest extends DaoTestBase {

    private ConceptNode root, child;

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

        messageDao.appendMessage(conn, root.getId(), sent);

        assertEquals(List.of(sent), messageDao.getMessagesByNode(conn, root.getId()));
    }

    @Test
    void messagesComeBackInAppendOrderEvenWithOutOfOrderTimes() throws SQLException {
        messageDao.appendMessage(conn, root.getId(), message(Message.Role.USER, "first", 5));
        messageDao.appendMessage(conn, root.getId(), message(Message.Role.ASSISTANT, "second", 3));

        assertEquals(List.of("first", "second"),
                messageDao.getMessagesByNode(conn, root.getId()).stream().map(Message::content).toList());
    }


}