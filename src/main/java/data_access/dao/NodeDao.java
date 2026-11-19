package data_access.dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import entity.ConceptNode;

public class NodeDao {

    private final Connection connection;

    public NodeDao(Connection connection) {
        this.connection = connection;
    }

    public void upsertNode(String topicId, ConceptNode node) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<ConceptNode> getNode(String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<String> getTopicIdByNode(String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<ConceptNode> getNodesByTopic(String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void deleteNode(String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
