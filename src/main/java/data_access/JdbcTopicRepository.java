package data_access;

import java.sql.*;
import java.util.*;

import data_access.dao.TopicDao;
import data_access.dao.TopicRow;
import data_access.dao.EdgeDao;
import data_access.dao.NodeDao;
import entity.Topic;
import entity.ConceptNode;
import entity.Edge;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.exceptions.RepositoryException;

public class JdbcTopicRepository implements TopicRepository {

    private final SqliteDatabase database;
    private final Connection connection;
    private final TopicDao topicDao = new TopicDao();
    private final NodeDao nodeDao = new NodeDao();
    private final EdgeDao edgeDao = new EdgeDao();

    private Topic currentTopic;

    public JdbcTopicRepository(SqliteDatabase sqliteDatabase) {
        this.database = sqliteDatabase;
    }


    // ---------- reading ----------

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
        try (Connection conn = database.openConnection()) {
            List<TopicSummary> summaries = new ArrayList<>();
            for (TopicRow topic : topicDao.getTopics(conn)) {
                summaries.add(new TopicSummary(topic.id(), topic.name(), topic.updatedAt()));
            }
            return summaries;
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't list the topics", e);
        }
    }

    @Override
    public void deleteNodes(Set<String> nodeIds) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Topic loadTopic(String topicId) {
        try (Connection conn  = database.openConnection()) {
            TopicRow topic = topicDao.getTopic(conn, topicId)
                .orElseThrow(() -> new RepositoryException("No topic with ID: " + topicId));
            List<ConceptNode> nodes = nodeDao.getNodesByTopic(conn, topicId);
            List<Edge> edges = edgeDao.getEdgesByTopic(conn, topicId);

            Topic newTopic = new Topic(topicId, topic.name(), topic.rootNodeId(), nodes, edges);
            currentTopic = newTopic;
            return newTopic;
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't load topic", e);
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("The saved topic is invalid", e);
        }
    }

}
