package data_access.dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.time.Instant;

import entity.Topic;

public class TopicDao {

    private final Connection connection;

    public TopicDao(Connection connection) {
        this.connection = connection;
    }

    public void upsertTopic(Topic topic, Instant updatedAt) {
        throw new UnsupportedOperationException("Not implemented yet");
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
