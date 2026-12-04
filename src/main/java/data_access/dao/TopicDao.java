package data_access.dao;

import java.sql.*;
import java.util.*;
import java.time.Instant;

import entity.Topic;

public class TopicDao {
    public static final String UPSERT_TOPIC = """
            INSERT INTO topics (id, title, overview, updated_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                title = excluded.title,
                overview = excluded.overview,
                updated_at = excluded.updated_at
            """;

    public void upsertTopic(Connection conn, Topic topic, Instant updatedAt) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(UPSERT_TOPIC)) {
            s.setString(1, topic.getId());
            s.setString(2, topic.getTitle());
            s.setString(3, topic.getOverview());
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

    public void deleteTopic(String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** updates updatedAt field of the topic */
    public void touch(String topicId, Instant time) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
