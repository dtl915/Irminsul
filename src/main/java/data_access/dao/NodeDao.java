package data_access.dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import entity.ConceptNode;

public class NodeDao {

    public void upsertNode(Connection c, String topicId, ConceptNode node) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<ConceptNode> getNode(Connection c, String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<String> getTopicIdByNode(Connection c, String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<ConceptNode> getNodesByTopic(Connection c, String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void deleteNode(Connection c, String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
