package data_access.dao;

import java.sql.Connection;
import java.util.List;
import entity.Edge;

public class EdgeDao {

    private final Connection connection;

    public EdgeDao(Connection connection) {
        this.connection = connection;
    }

    /** add edge if absent in database */
    public void addEdge(String topicId, Edge edge) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Edge> getEdgesByTopic(String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
