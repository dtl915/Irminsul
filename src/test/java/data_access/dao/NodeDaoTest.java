package data_access.dao;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.ConceptNode.States;                                       // CHECK enum location
import entity.Message;
import entity.Topic;

import java.sql.SQLException;
import java.time.Instant;
import java.util.*;


class NodeDaoTest extends DaoTestBase {

    @Test
    void upsertThenGetRoundTripsEveryField() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        Topic topic = new Topic("Recursion", root);
        insertTopic(topic, 1);
        ConceptNode child = new ConceptNode("c-1", "Base case", "## Overview", States.MASTERED, true);

        nodeDao.upsertNode(conn, topic.getId(), child);

        ConceptNode stored = nodeDao.getNode(conn, "c-1").orElseThrow();
        assertEquals("Base case", stored.getTitle());
        assertEquals("## Overview", stored.getOverview());
        assertEquals(States.MASTERED, stored.getState());
        assertTrue(stored.isExpanded());
    }

    @Test
    void upsertUpdatesInPlaceAndKeepsMessages() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        Topic topic = new Topic("Recursion", root);
        insertTopic(topic, 1);
        messageDao.appendMessage(conn, root.getId(),
                new Message(Message.Role.USER, "keep me", Instant.ofEpochMilli(1)));

        root.setTitle("Recursion basics");
        nodeDao.upsertNode(conn, topic.getId(), root);

        assertEquals("Recursion basics", nodeDao.getNode(conn, root.getId()).orElseThrow().getTitle());
        assertEquals(1, count("SELECT COUNT(*) FROM nodes"));
        assertEquals(1, count("SELECT COUNT(*) FROM messages"));   // not wiped by the update
    }


}
