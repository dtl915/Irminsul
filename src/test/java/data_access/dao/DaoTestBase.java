package data_access.dao;

import data_access.SqliteDatabase;
import entity.ConceptNode;
import entity.Edge;
import entity.Topic;

import java.nio.file.Path;
import java.sql.*;
import java.time.Instant;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** A fresh database file and an open connection for each test. */
abstract class DaoTestBase {

    @TempDir
    Path tempDir;

    protected Connection conn;

    protected final TopicDao topicDao = new TopicDao();
    protected final NodeDao nodeDao = new NodeDao();
    protected final EdgeDao edgeDao = new EdgeDao();
    protected final MessageDao messageDao = new MessageDao();

    @BeforeEach
    void openDatabase() throws SQLException {
        conn = new SqliteDatabase(tempDir.resolve("test.db")).openConnection();
    }

    @AfterEach
    void closeDatabase() throws SQLException {
        conn.close();
    }

    /** Saves a topic with all its nodes and edges in one transaction (topic row first). */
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