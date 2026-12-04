package data_access.dao;

import java.sql.*;
import java.util.*;
import java.time.Instant;

import entity.Topic;

public class TopicDao {

    private static final String UPSERT_TOPIC = """
            INSERT INTO topics (id, topic_name, root_node_id, updated_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                topic_name = excluded.topic_name,
                root_node_id = excluded.root_node_id,
                updated_at = excluded.updated_at
            """;

    private static final String GET_TOPIC = """
            SELECT topic_name, root_node_id, updated_at
            FROM topics
            WHERE id = ?
            """;

    private static final String DELETE_TOPIC = """
            DELETE FROM topics WHERE id = ?
            """;

    private static final String TOUCH = """
            UPDATE topics SET updated_at = ? WHERE id = ?
            """;

    private static final String GET_TOPICS = """
            SELECT id, topic_name, root_node_id, updated_at
            FROM topics
            ORDER BY updated_at DESC, rowid DESC
            """;

    public void upsertTopic(Connection conn, Topic topic, Instant updatedAt) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(UPSERT_TOPIC)) {
            s.setString(1, topic.getId());
            s.setString(2, topic.getName());
            s.setString(3, topic.getRootNodeId());
            s.setLong(4, updatedAt.toEpochMilli());
            s.executeUpdate();
        }
    }

    public Optional<TopicRow> getTopic(Connection conn, String topicId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(GET_TOPIC)) {
            s.setString(1, topicId);
            try (ResultSet rs = s.executeQuery()) {
                if (rs.next()) {
                    String topicName = rs.getString("topic_name");
                    String rootNodeId = rs.getString("root_node_id");
                    Instant updatedAt = Instant.ofEpochMilli(rs.getLong("updated_at"));
                    return Optional.of(new TopicRow(topicId, topicName, rootNodeId, updatedAt));
                }
                return Optional.empty();
            }
        }
    }

    /** most recent topics first */
    public List<TopicRow> getTopics(Connection conn) throws SQLException {
        List<TopicRow> topics = new ArrayList<>();
        try (PreparedStatement s = conn.prepareStatement(GET_TOPICS)) {
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    String topicId = rs.getString("id");
                    String topicName = rs.getString("topic_name");
                    String rootNodeId = rs.getString("root_node_id");
                    Instant updatedAt = Instant.ofEpochMilli(rs.getLong("updated_at"));
                    topics.add(new TopicRow(topicId, topicName, rootNodeId, updatedAt));
                }
            }
        }
        return topics;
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
            s.setLong(1, time.toEpochMilli());
            s.setString(2, topicId);
            s.executeUpdate();
        }
    }
}
