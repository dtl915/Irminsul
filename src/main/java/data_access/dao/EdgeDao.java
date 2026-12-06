package data_access.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import entity.Edge;

public class EdgeDao {

    /** Adds an edge, unless the topic already has it. */
    private static final String ADD_EDGE = """
            INSERT INTO edges (topic_id, from_node_id, to_node_id)
            VALUES (?, ?, ?)
            ON CONFLICT (from_node_id, to_node_id) DO NOTHING
            """;

    /** Reads every edge of a topic. */
    private static final String GET_EDGES_BY_TOPIC = """
            SELECT from_node_id, to_node_id
            FROM edges
            WHERE topic_id = ?
            ORDER BY rowid
            """;

    /**
     * Adds the edge, unless the database already has it.
     *
     * @param conn    the connection to write through
     * @param topicId the topic the edge belongs to
     * @param edge    the edge to add
     * @throws SQLException if the insert fails
     */
    public void addEdge(Connection conn, String topicId, Edge edge) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(ADD_EDGE)) {
            int param = 1;
            s.setString(param++, topicId);
            s.setString(param++, edge.fromNodeId());
            s.setString(param++, edge.toNodeId());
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
