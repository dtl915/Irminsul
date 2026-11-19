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

    private final Connection connection;
    private final TopicDao topicDao;
    private final NodeDao nodeDao;
    private final EdgeDao edgeDao;

    public JdbcTopicRepository(Connection connection) {
        this.connection = connection;
        this.topicDao = new TopicDao(connection);
        this.nodeDao = new NodeDao(connection);
        this.edgeDao = new EdgeDao(connection);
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
