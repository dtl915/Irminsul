package data_access.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.ConceptNode.States;
import entity.Message;
import entity.Topic;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;


class NodeDaoTest extends DaoTestBase {

    @Test
    void upsertThenGetRoundTripsEveryField() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        Topic topic = new Topic("Recursion", root);
        insertTopic(topic, 1);
        ConceptNode child = new ConceptNode("c-1", "Base case", "## Overview", States.MASTERED, true);

        nodeDao().upsertNode(conn(), topic.getId(), child);

        ConceptNode stored = nodeDao().getNode(conn(), "c-1").orElseThrow();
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
        messageDao().appendMessage(conn(), root.getId(),
                new Message(Message.Role.USER, "keep me", Instant.ofEpochMilli(1)));

        root.setTitle("Recursion basics");
        nodeDao().upsertNode(conn(), topic.getId(), root);

        assertEquals("Recursion basics", nodeDao().getNode(conn(), root.getId()).orElseThrow().getTitle());
        assertEquals(1, count("SELECT COUNT(*) FROM nodes"));
        assertEquals(1, count("SELECT COUNT(*) FROM messages"));   // not wiped by the update
    }

    @Test
    void getNodesByTopicKeepsInsertionOrderAndOnlyThatTopic() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        Topic a = new Topic("A", root);
        ConceptNode first = new ConceptNode("First");
        ConceptNode second = new ConceptNode("Second");
        a.addChild(root.getId(), first);
        a.addChild(root.getId(), second);
        Topic b = new Topic("B", new ConceptNode("Other"));
        insertTopic(a, 1);
        insertTopic(b, 2);

        List<String> ids = nodeDao().getNodesByTopic(conn(), a.getId()).stream().map(ConceptNode::getId).toList();

        assertEquals(List.of(root.getId(), first.getId(), second.getId()), ids);
    }

    @Test
    void getTopicIdByNodeFindsTheTopic() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        Topic topic = new Topic("Recursion", root);
        insertTopic(topic, 1);

        assertEquals(topic.getId(), nodeDao().getTopicIdByNode(conn(), root.getId()).orElseThrow());
        assertTrue(nodeDao().getTopicIdByNode(conn(), "no-such-node").isEmpty());
    }

    @Test
    void unknownNodeReturnsEmpty() throws SQLException {
        assertTrue(nodeDao().getNode(conn(), "no-such-node").isEmpty());
    }

    @Test
    void deleteNodeCascadesToItsEdgesAndMessages() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        ConceptNode child = new ConceptNode("Base case");
        Topic topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        insertTopic(topic, 1);
        messageDao().appendMessage(conn(), child.getId(),
                new Message(Message.Role.USER, "bye", Instant.ofEpochMilli(1)));

        nodeDao().deleteNode(conn(), child.getId());

        assertTrue(nodeDao().getNode(conn(), child.getId()).isEmpty());
        assertEquals(0, count("SELECT COUNT(*) FROM edges"));
        assertEquals(0, count("SELECT COUNT(*) FROM messages"));
    }

    @Test
    void rootCannotBeDeletedWhileItsTopicExists() throws SQLException {
        ConceptNode root = new ConceptNode("Recursion");
        insertTopic(new Topic("Recursion", root), 1);

        assertThrows(SQLException.class, () -> nodeDao().deleteNode(conn(), root.getId()));
    }
}
