package data_access;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

public final class JdbcTopicRepository implements TopicRepository {

    /** The database the topics are stored in. */
    private final SqliteDatabase database;
    /** Reads and writes the topics table. */
    private final TopicDao topicDao = new TopicDao();
    /** Reads and writes the nodes table. */
    private final NodeDao nodeDao = new NodeDao();
    /** Reads and writes the edges table. */
    private final EdgeDao edgeDao = new EdgeDao();

    /** The topic loaded or saved last, or null if there is none. */
    private Topic currentTopic;

    /**
     * Creates the repository.
     *
     * @param sqliteDatabase the database to read and write
     */
    public JdbcTopicRepository(SqliteDatabase sqliteDatabase) {
        this.database = sqliteDatabase;
    }


    @Override
    public Topic getCurrentTopic() {
        if (currentTopic == null) {
            throw new IllegalStateException("No topic is open");
        }
        return currentTopic;
    }

    @Override
    public void save(Topic topic) {
        if (topic == null) {
            throw new RepositoryException("Topic cannot be null");
        }
        try (Connection conn = database.openConnection()) {
            conn.setAutoCommit(false);
            try {
                topicDao.upsertTopic(conn, topic, Instant.now());
                Set<String> currentNodeIds = new HashSet<>();
                for (ConceptNode node : topic.getNodes()) {
                    nodeDao.upsertNode(conn, topic.getId(), node);
                    currentNodeIds.add(node.getId());
                }
                for (ConceptNode node : nodeDao.getNodesByTopic(conn, topic.getId())) {
                    if (!currentNodeIds.contains(node.getId())) {
                        nodeDao.deleteNode(conn, node.getId());
                    }
                }
                for (Edge edge : topic.getEdges()) {
                    edgeDao.addEdge(conn, topic.getId(), edge);
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't save the topic", e);
        }
        currentTopic = topic;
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
        if (nodeIds.isEmpty()) {
            return;
        }
        try (Connection conn = database.openConnection()) {
            conn.setAutoCommit(false);
            try {
                String anyId = nodeIds.iterator().next();
                String topicId = nodeDao.getTopicIdByNode(conn, anyId)
                    .orElseThrow(() -> new RepositoryException("No saved node with ID: " + anyId, null));

                for (String nodeId : nodeIds) {
                    nodeDao.deleteNode(conn, nodeId);
                }
                topicDao.touch(conn, topicId, Instant.now());
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't delete the concepts", e);
        }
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
