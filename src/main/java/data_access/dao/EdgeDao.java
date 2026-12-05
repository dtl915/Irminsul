package data_access.dao;

import java.sql.*;
import java.util.*;
import entity.Edge;

public class EdgeDao {

    private static final String ADD_EDGE = """
            INSERT INTO edges (topic_id, from_node_id, to_node_id)
            VALUES (?, ?, ?)
            ON CONFLICT (from_node_id, to_node_id) DO NOTHING
            """;
    
    private static final String GET_EDGES_BY_TOPIC = """
            SELECT from_node_id, to_node_id
            FROM edges
            WHERE topic_id = ?
            ORDER BY rowid
            """;

    /** add edge if absent in database */
    public void addEdge(Connection conn, String topicId, Edge edge) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(ADD_EDGE)) {
            s.setString(1, topicId);
            s.setString(2, edge.fromNodeId());
            s.setString(3, edge.toNodeId());
            s.executeUpdate();
        }
    }

    /**
     * Reads every edge of a topic.
     *
     * @param conn    an open connection
     * @param topicId the topic's id
     * @return the topic's edges, empty if it has none
     * @throws SQLException if the query fails
     */
    public List<Edge> getEdgesByTopic(Connection conn, String topicId) throws SQLException {
        List<Edge> edges = new ArrayList<>();
        try (PreparedStatement s = conn.prepareStatement(GET_EDGES_BY_TOPIC)) {
            s.setString(1, topicId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    String fromNodeId = rs.getString("from_node_id");
                    String toNodeId = rs.getString("to_node_id");
                    edges.add(new Edge(fromNodeId, toNodeId));
                }
            }
        }
        return edges;
    }
}