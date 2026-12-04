package data_access.dao;

import java.sql.*;
import java.util.*;

import entity.ConceptNode;
import entity.ConceptNode.States;

public class NodeDao {

    private static final String UPSERT_NODE = """
            INSERT INTO nodes (id, topic_id, title, overview, node_state, expanded)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                title = excluded.title,
                overview = excluded.overview,
                node_state = excluded.node_state,
                expanded = excluded.expanded
            """;

    private static final String FIND_BY_NODE_ID = """
            SELECT title, overview, node_state, expanded
            FROM nodes
            WHERE id = ?
            """;

    private static final String GET_TOPIC_ID_BY_NODE = """
            SELECT topic_id FROM nodes WHERE id = ?
            """;

    private static final String GET_NODES_BY_TOPIC = """
            SELECT id, title, overview, node_state, expanded
            FROM nodes
            WHERE topic_id = ?
            ORDER BY rowid
            """;

    private static final String DELETE_NODE = """
            DELETE FROM nodes WHERE id = ?
            """;


    // Inserts the node, or updates it if a node with the same ID already exists.
    // The update keeps the row so its edges and messages are preserved.
    public void upsertNode(Connection conn, String topicId, ConceptNode node) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(UPSERT_NODE)) {
            s.setString(1, node.getId());
            s.setString(2, topicId);
            s.setString(3, node.getTitle());
            s.setString(4, node.getOverview());
            s.setString(5, node.getState().name());
            s.setBoolean(6, node.isExpanded());
            s.executeUpdate();
        }
    }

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

    public void deleteNode(Connection conn, String nodeId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(DELETE_NODE)) {
            s.setString(1, nodeId);
            s.executeUpdate();
        }
    }

}
