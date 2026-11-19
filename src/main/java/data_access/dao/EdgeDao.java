package data_access.dao;

import java.sql.Connection;
import java.util.List;
import entity.Edge;

public class EdgeDao {

    /** add edge if absent in database */
    public void addEdge(Connection c, String topicId, Edge edge) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Edge> getEdgesByTopic(Connection c, String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
