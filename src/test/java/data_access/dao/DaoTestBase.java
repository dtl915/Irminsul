package data_access.dao;

import data_access.SqliteDatabase;
import entity.ConceptNode;
import entity.Edge;
import entity.Topic;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** A fresh database file and an open connection for each test. */
abstract class DaoTestBase {

    /** A folder for this test's database. */
    @TempDir
    private Path tempDir;

    /** The connection to this test's database. */
    private Connection conn;

    /** The topic DAO under test. */
    private final TopicDao topicDao = new TopicDao();
    /** The node DAO under test. */
    private final NodeDao nodeDao = new NodeDao();
    /** The edge DAO under test. */
    private final EdgeDao edgeDao = new EdgeDao();
    /** The message DAO under test. */
    private final MessageDao messageDao = new MessageDao();

    /**
     * Returns the connection to this test's database.
     *
     * @return the open connection
     */
    protected Connection conn() {
        return conn;
    }

    /**
     * Returns the topic DAO under test.
     *
     * @return the DAO
     */
    protected TopicDao topicDao() {
        return topicDao;
    }

    /**
     * Returns the node DAO under test.
     *
     * @return the DAO
     */
    protected NodeDao nodeDao() {
        return nodeDao;
    }

    /**
     * Returns the edge DAO under test.
     *
     * @return the DAO
     */
    protected EdgeDao edgeDao() {
        return edgeDao;
    }

    /**
     * Returns the message DAO under test.
     *
     * @return the DAO
     */
    protected MessageDao messageDao() {
        return messageDao;
    }

    @BeforeEach
    void openDatabase() throws SQLException {
        conn = new SqliteDatabase(tempDir.resolve("test.db")).openConnection();
    }

    @AfterEach
    void closeDatabase() throws SQLException {
        conn.close();
    }

    /**
     * Saves a topic with all its nodes and edges in one transaction (topic row first).
     *
     * @param topic     the topic to save
     * @param updatedAt the topic's updatedAt time, in epoch milliseconds
     * @throws SQLException if an insert fails
     */
    protected void insertTopic(Topic topic, long updatedAt) throws SQLException {
        conn.setAutoCommit(false);
        topicDao.upsertTopic(conn, topic, Instant.ofEpochMilli(updatedAt));
        for (ConceptNode node : topic.getNodes()) {
            nodeDao.upsertNode(conn, topic.getId(), node);
        }
        for (Edge edge : topic.getEdges()) {
            edgeDao.addEdge(conn, topic.getId(), edge);
        }
        conn.commit();
        conn.setAutoCommit(true);
    }

    protected int count(String sql) throws SQLException {
        try (Statement s = conn.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
