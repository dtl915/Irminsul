package data_access;

import java.sql.Connection;
import java.util.List;
import java.util.Set;

import data_access.dao.TopicDao;
import data_access.dao.EdgeDao;
import data_access.dao.NodeDao;
import entity.Topic;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;

public class JdbcTopicRepository implements TopicRepository {

    private Connection connection;
    private TopicDao topicDao;
    private NodeDao nodeDao;
    private EdgeDao edgeDao;

    public JdbcTopicRepository(String url) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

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
    public void deleteNodes(Set<String> nodeIds) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Topic loadTopic(String topicId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
