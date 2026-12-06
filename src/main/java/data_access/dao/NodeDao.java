package data_access.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entity.ConceptNode;
import entity.ConceptNode.States;

public class NodeDao {

    /** Adds a node, or updates it if its id is already stored. */
    private static final String UPSERT_NODE = """
            INSERT INTO nodes (id, topic_id, title, overview, node_state, expanded)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                title = excluded.title,
                overview = excluded.overview,
                node_state = excluded.node_state,
                expanded = excluded.expanded
            """;

    /** Reads one node by its id. */
    private static final String FIND_BY_NODE_ID = """
            SELECT title, overview, node_state, expanded
            FROM nodes
            WHERE id = ?
            """;

    /** Reads the id of the topic a node belongs to. */
    private static final String GET_TOPIC_ID_BY_NODE = """
            SELECT topic_id FROM nodes WHERE id = ?
            """;

    /** Reads every node of a topic. */
    private static final String GET_NODES_BY_TOPIC = """
            SELECT id, title, overview, node_state, expanded
            FROM nodes
            WHERE topic_id = ?
            ORDER BY rowid
            """;

    /** Deletes one node. */
    private static final String DELETE_NODE = """
            DELETE FROM nodes WHERE id = ?
            """;


    /**
     * Inserts the node, or updates it if a node with the same id already exists.
     * The update keeps the row, so its edges and messages are preserved.
     *
     * @param conn    an open connection
     * @param topicId the topic the node belongs to
     * @param node    the node to store
     * @throws SQLException if the statement fails
     */
    public void upsertNode(Connection conn, String topicId, ConceptNode node) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(UPSERT_NODE)) {
            int param = 1;
            s.setString(param++, node.getId());
            s.setString(param++, topicId);
            s.setString(param++, node.getTitle());
            s.setString(param++, node.getOverview());
            s.setString(param++, node.getState().name());
            s.setBoolean(param++, node.isExpanded());
            s.executeUpdate();
        }
    }

    /**
     * Reads one node.
     *
     * @param conn   an open connection
     * @param nodeId the node's id
     * @return the node, or empty if there is none with that id
     * @throws SQLException if the query fails
     */
    public Optional<ConceptNode> getNode(Connection conn, String nodeId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(FIND_BY_NODE_ID)) {
            s.setString(1, nodeId);
            try (ResultSet rs = s.executeQuery()) {
                if (rs.next()) {
                    String title = rs.getString("title");
                    String overview = rs.getString("overview");
                    States state = States.valueOf(rs.getString("node_state"));
                    boolean expanded = rs.getBoolean("expanded");
                    ConceptNode node = new ConceptNode(nodeId, title, overview, state, expanded);
                    return Optional.of(node);
                }
                return Optional.empty();
            }
        }
    }

    /**
     * Finds the topic a node belongs to.
     *
     * @param conn   an open connection
     * @param nodeId the node's id
     * @return the topic's id, or empty if there is no such node
     * @throws SQLException if the query fails
     */
    public Optional<String> getTopicIdByNode(Connection conn, String nodeId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(GET_TOPIC_ID_BY_NODE)) {
            s.setString(1, nodeId);
            try (ResultSet rs = s.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getString("topic_id"));
                }
                return Optional.empty();
            }
        }
    }

    /**
     * Reads every node of a topic, in the order they were stored.
     *
     * @param conn    an open connection
     * @param topicId the topic's id
     * @return the topic's nodes, empty if it has none
     * @throws SQLException if the query fails
     */
    public List<ConceptNode> getNodesByTopic(Connection conn, String topicId) throws SQLException {
        List<ConceptNode> nodes = new ArrayList<>();
        try (PreparedStatement s = conn.prepareStatement(GET_NODES_BY_TOPIC)) {
            s.setString(1, topicId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    String nodeId = rs.getString("id");
                    String title = rs.getString("title");
                    String overview = rs.getString("overview");
                    States state = States.valueOf(rs.getString("node_state"));
                    boolean expanded = rs.getBoolean("expanded");
                    ConceptNode node = new ConceptNode(nodeId, title, overview, state, expanded);
                    nodes.add(node);
                }
            }
        }
        return nodes;
    }

    /**
     * Deletes a node. Rows that depend on it, such as its edges and messages,
     * are removed by the database's foreign keys.
     *
     * @param conn   an open connection
     * @param nodeId the node's id
     * @throws SQLException if the statement fails
     */
    public void deleteNode(Connection conn, String nodeId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(DELETE_NODE)) {
            s.setString(1, nodeId);
            s.executeUpdate();
        }
    }

}
