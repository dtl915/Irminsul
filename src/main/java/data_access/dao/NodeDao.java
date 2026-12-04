package data_access.dao;

import java.sql.*;
import java.util.*;

import entity.ConceptNode;
import entity.ConceptNode.States;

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



    public void deleteNode(Connection conn, String nodeId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(DELETE_NODE)) {
            s.setString(1, nodeId);
            s.executeUpdate();
        }
    }

}
