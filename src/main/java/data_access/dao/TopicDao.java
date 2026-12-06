package data_access.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.time.Instant;

import entity.Topic;

public class TopicDao {

    /** Adds a topic, or updates it if its id is already stored. */
    private static final String UPSERT_TOPIC = """
            INSERT INTO topics (id, topic_name, root_node_id, updated_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                topic_name = excluded.topic_name,
                root_node_id = excluded.root_node_id,
                updated_at = excluded.updated_at
            """;

    /** Reads one topic by its id. */
    private static final String GET_TOPIC = """
            SELECT topic_name, root_node_id, updated_at
            FROM topics
            WHERE id = ?
            """;

    /** Deletes one topic. */
    private static final String DELETE_TOPIC = """
            DELETE FROM topics WHERE id = ?
            """;

    /** Sets a topic's updatedAt time. */
    private static final String TOUCH = """
            UPDATE topics SET updated_at = ? WHERE id = ?
            """;

    /** Reads every topic, most recently updated first. */
    private static final String GET_TOPICS = """
            SELECT id, topic_name, root_node_id, updated_at
            FROM topics
            ORDER BY updated_at DESC, rowid DESC
            """;

    /**
     * Inserts the topic, or updates its name, root and time if it already exists.
     *
     * @param conn      an open connection
     * @param topic     the topic to store
     * @param updatedAt when the topic last changed
     * @throws SQLException if the statement fails
     */
    public void upsertTopic(Connection conn, Topic topic, Instant updatedAt) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(UPSERT_TOPIC)) {
            int param = 1;
            s.setString(param++, topic.getId());
            s.setString(param++, topic.getName());
            s.setString(param++, topic.getRootNodeId());
            s.setLong(param++, updatedAt.toEpochMilli());
            s.executeUpdate();
        }
    }

    /**
     * Reads one topic's row, without its nodes or edges.
     *
     * @param conn    an open connection
     * @param topicId the topic's id
     * @return the row, or empty if there is no such topic
     * @throws SQLException if the query fails
     */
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

    /**
     * Lists every saved topic, most recently updated first.
     *
     * @param conn the connection to read through
     * @return one row per topic
     * @throws SQLException if the query fails
     */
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

    /**
     * Deletes a topic. Its nodes, edges and messages are removed by the database's
     * foreign keys.
     *
     * @param conn    an open connection
     * @param topicId the topic's id
     * @throws SQLException if the statement fails
     */
    public void deleteTopic(Connection conn, String topicId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(DELETE_TOPIC)) {
            s.setString(1, topicId);
            s.executeUpdate();
        }
    }

    /**
     * Sets the topic's updatedAt field.
     *
     * @param conn    the connection to write through
     * @param topicId the topic to update
     * @param time    the new updatedAt time
     * @throws SQLException if the update fails
     */
    public void touch(Connection conn, String topicId, Instant time) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(TOUCH)) {
            s.setLong(1, time.toEpochMilli());
            s.setString(2, topicId);
            s.executeUpdate();
        }
    }
}
