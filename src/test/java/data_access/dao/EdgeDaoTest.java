package data_access.dao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import java.sql.SQLException;
import java.util.List;


class EdgeDaoTest extends DaoTestBase {

    /** The topic the edges belong to. */
    private Topic topic;
    /** The topic's root. */
    private ConceptNode root;
    /** The first node linked to the root. */
    private ConceptNode first;
    /** The second node linked to the root. */
    private ConceptNode second;

    /** A saved topic with three nodes and no edges yet. */
    @BeforeEach
    void saveNodesWithoutEdges() throws SQLException {
        root = new ConceptNode("Recursion");
        topic = new Topic("Recursion", root);
        insertTopic(topic, 1);                       // topic row + root only

        first = new ConceptNode("First");
        second = new ConceptNode("Second");
        nodeDao().upsertNode(conn(), topic.getId(), first);
        nodeDao().upsertNode(conn(), topic.getId(), second);
    }

    @Test
    void addThenGetInInsertionOrder() throws SQLException {
        edgeDao().addEdge(conn(), topic.getId(), new Edge(root.getId(), second.getId()));
        edgeDao().addEdge(conn(), topic.getId(), new Edge(root.getId(), first.getId()));

        assertEquals(List.of(new Edge(root.getId(), second.getId()), new Edge(root.getId(), first.getId())),
                edgeDao().getEdgesByTopic(conn(), topic.getId()));
    }

    @Test
    void duplicateEdgeIsSkippedWithoutError() throws SQLException {
        Edge edge = new Edge(root.getId(), first.getId());
        edgeDao().addEdge(conn(), topic.getId(), edge);

        assertDoesNotThrow(() -> edgeDao().addEdge(conn(), topic.getId(), edge));
        assertEquals(1, count("SELECT COUNT(*) FROM edges"));
    }

    @Test
    void edgeToAMissingNodeFails() {
        assertThrows(SQLException.class,
                () -> edgeDao().addEdge(conn(), topic.getId(), new Edge(root.getId(), "no-such-node")));
    }

    @Test
    void edgeBetweenTwoTopicsFails() throws SQLException {
        ConceptNode otherRoot = new ConceptNode("Other");
        insertTopic(new Topic("Other", otherRoot), 2);

        assertThrows(SQLException.class,
                () -> edgeDao().addEdge(conn(), topic.getId(), new Edge(root.getId(), otherRoot.getId())));
    }

    @Test
    void getEdgesByTopicReturnsOnlyThatTopicsEdges() throws SQLException {
        edgeDao().addEdge(conn(), topic.getId(), new Edge(root.getId(), first.getId()));
        ConceptNode otherRoot = new ConceptNode("Other");
        Topic other = new Topic("Other", otherRoot);
        other.addChild(otherRoot.getId(), new ConceptNode("Other child"));
        insertTopic(other, 2);

        assertEquals(List.of(new Edge(root.getId(), first.getId())),
                edgeDao().getEdgesByTopic(conn(), topic.getId()));
    }
}
