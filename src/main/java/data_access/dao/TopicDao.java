package data_access.dao;

import java.sql.*;
import java.util.*;
import java.time.Instant;

import entity.Topic;

public class TopicDao {
    public static final String UPSERT_TOPIC = """
            INSERT INTO topics (id, topic_name, root_node_id, updated_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                topic_name = excluded.topic_name,
                root_node_id = excluded.root_node_id,
                updated_at = excluded.updated_at
            """;

    public static final String DELETE_TOPIC = """
            DELETE FROM topics WHERE id = ?
            """;

    public static final String TOUCH = """
            UPDATE topics SET updated_at = ? WHERE id = ?
            """;

    public void upsertTopic(Connection conn, Topic topic, Instant updatedAt) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(UPSERT_TOPIC)) {
            s.setString(1, topic.getId());
            s.setString(2, topic.getName());
            s.setString(3, topic.getRootNodeId());
            s.setTimestamp(4, Timestamp.from(updatedAt));
            s.executeUpdate();
        }
    }

    public Optional<TopicRow> getTopic(String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** most recent topics first */
    public List<TopicRow> getTopics() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void deleteTopic(Connection conn, String topicId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(DELETE_TOPIC)) {
            s.setString(1, topicId);
            s.executeUpdate();
        }
    }

    /** updates updatedAt field of the topic */
    public void touch(Connection conn, String topicId, Instant time) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(TOUCH)) {
            s.setTimestamp(1, Timestamp.from(time));
            s.setString(2, topicId);
            s.executeUpdate();
        }
    }

}
