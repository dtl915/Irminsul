package data_access.dao;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Message;
import entity.Topic;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;


class TopicDaoTest extends DaoTestBase {

    @Test
    void upsertThenGetReturnsTheSameFields() throws SQLException {
        Topic topic = new Topic("Recursion", new ConceptNode("Recursion"));
        insertTopic(topic, 100);

        TopicRow row = topicDao.getTopic(conn, topic.getId()).orElseThrow();
        assertEquals("Recursion", row.name());                          // CHECK TopicRow accessors
        assertEquals(topic.getRootNodeId(), row.rootNodeId());
        assertEquals(Instant.ofEpochMilli(100), row.updatedAt());
    }

    @Test
    void upsertingAgainUpdatesWithoutASecondRow() throws SQLException {
        Topic topic = new Topic("Recursion", new ConceptNode("Recursion"));
        insertTopic(topic, 100);
        topic.setName("Recursion basics");

        topicDao.upsertTopic(conn, topic, Instant.ofEpochMilli(200));

        assertEquals(1, count("SELECT COUNT(*) FROM topics"));
        assertEquals("Recursion basics", topicDao.getTopic(conn, topic.getId()).orElseThrow().name());
    }


}
