package data_access.dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import entity.Topic;

public class TopicDao {

    public void upsertTopic(Connection c, Topic topic, long updatedAt) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<TopicRow> getTopic(Connection c, String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** most recent topics first */
    public List<TopicRow> getTopics(Connection c) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void deleteTopic(Connection c, String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** updates updatedAt field of the topic */
    public void touch(Connection c, String topicId, long time) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
