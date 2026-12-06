package data_access.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Message;
import entity.Topic;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;


class TopicDaoTest extends DaoTestBase {

    @Test
    void upsertThenGetReturnsTheSameFields() throws SQLException {
        Topic topic = new Topic("Recursion", new ConceptNode("Recursion"));
        insertTopic(topic, 100);

        TopicRow row = topicDao().getTopic(conn(), topic.getId()).orElseThrow();
        assertEquals("Recursion", row.name());                          // CHECK TopicRow accessors
        assertEquals(topic.getRootNodeId(), row.rootNodeId());
        assertEquals(Instant.ofEpochMilli(100), row.updatedAt());
    }

    @Test
    void upsertingAgainUpdatesWithoutASecondRow() throws SQLException {
        Topic topic = new Topic("Recursion", new ConceptNode("Recursion"));
        insertTopic(topic, 100);
        topic.setName("Recursion basics");

        topicDao().upsertTopic(conn(), topic, Instant.ofEpochMilli(200));

        assertEquals(1, count("SELECT COUNT(*) FROM topics"));
        assertEquals("Recursion basics", topicDao().getTopic(conn(), topic.getId()).orElseThrow().name());
    }

    @Test
    void unknownTopicReturnsEmpty() throws SQLException {
        assertTrue(topicDao().getTopic(conn(), "no-such-topic").isEmpty());
    }

    @Test
    void getTopicsListsNewestFirst() throws SQLException {
        Topic older = new Topic("Older", new ConceptNode("Older"));
        Topic newer = new Topic("Newer", new ConceptNode("Newer"));
        insertTopic(older, 100);
        insertTopic(newer, 200);

        List<TopicRow> rows = topicDao().getTopics(conn());
        assertEquals(List.of(newer.getId(), older.getId()), rows.stream().map(TopicRow::id).toList());
    }

    @Test
    void touchChangesOnlyTheUpdateTime() throws SQLException {
        Topic topic = new Topic("Recursion", new ConceptNode("Recursion"));
        insertTopic(topic, 100);

        topicDao().touch(conn(), topic.getId(), Instant.ofEpochMilli(500));

        TopicRow row = topicDao().getTopic(conn(), topic.getId()).orElseThrow();
        assertEquals(Instant.ofEpochMilli(500), row.updatedAt());
        assertEquals("Recursion", row.name());
    }

    @Test
    void deleteTopicRemovesEverythingInItAndNothingElse() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        Topic a = new Topic("A", root);
        a.addChild(root.getId(), new ConceptNode("Base case"));
        Topic b = new Topic("B", new ConceptNode("Linear algebra"));
        insertTopic(a, 100);
        insertTopic(b, 200);
        messageDao().appendMessage(conn(), root.getId(),
                new Message(Message.Role.USER, "hi", Instant.ofEpochMilli(1)));

        topicDao().deleteTopic(conn(), a.getId());

        assertTrue(topicDao().getTopic(conn(), a.getId()).isEmpty());
        assertEquals(1, count("SELECT COUNT(*) FROM nodes"));      // only B's root
        assertEquals(0, count("SELECT COUNT(*) FROM edges"));
        assertEquals(0, count("SELECT COUNT(*) FROM messages"));
        assertTrue(topicDao().getTopic(conn(), b.getId()).isPresent());
    }
}
