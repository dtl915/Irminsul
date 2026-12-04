package data_access.dao;

import java.sql.*;
import java.util.*;

import entity.ConceptNode;

public class NodeDao {

    private static final String UPSERT_NODE = """
            INSERT INTO nodes (id, topic_id, title, overview, state, expanded)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                title = excluded.title,
                overview = excluded.overview,
                state = excluded.state,
                expanded = excluded.expanded
            """;

    private static final String FIND_BY_NODE_ID = """
            SELECT topic_id, title, overview, state, expanded
            FROM nodes
            WHERE id = ?
            """;

    private static final String GET_TOPIC_ID_BY_NODE = """
            SELECT topic_id FROM nodes WHERE id = ?
            """;

    private static final String GET_NODES_BY_TOPIC = """
            SELECT id, title, overview, state, expanded
            FROM nodes
            WHERE topic_id = ?
            ORDER BY rowid
            """;

    private static final String DELETE_NODE = """
            DELETE FROM nodes WHERE id = ?
            """;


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
