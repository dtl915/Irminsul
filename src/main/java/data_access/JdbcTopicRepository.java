package data_access;

import java.util.List;
import java.util.Set;

import entity.Topic;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;

public class JdbcTopicRepository implements TopicRepository {

    @Override
    public Topic getCurrentTopic() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void save(Topic topic) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<TopicSummary> listTopics() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void deleteNodes(Set<String> nodes) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Topic loadTopic(String topicName) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
