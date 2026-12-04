package data_access.dao;

import java.sql.*;
import java.util.*;
import entity.Edge;

public class EdgeDao {

    private static final String ADD_EDGE = """
            INSERT OR IGNORE INTO edges (topic_id, from_node_id, to_node_id)
            VALUES (?, ?, ?)
            """;
    
    private static final String GET_EDGES_BY_TOPIC = """
            SELECT from_node_id, to_node_id
            FROM edges
            WHERE topic_id = ?
            """;

    /** add edge if absent in database */
    public void addEdge(String topicId, Edge edge) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Edge> getEdgesByTopic(String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
