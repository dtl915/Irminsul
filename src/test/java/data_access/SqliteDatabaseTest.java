package data_access;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

import use_case.exceptions.RepositoryException;


class SqliteDatabaseTest {

    @TempDir
    Path tempDir;

    private Path dbFile() {
        return tempDir.resolve("test.db");
    }

    /** Runs a query that returns one integer, e.g. a count or a PRAGMA. */
    private static int queryInt(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void execute(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    /** A topic "t" with root "r" and child "c", linked by an edge, with one message on "c". */
    private static void insertSampleTopic(Connection c) throws SQLException {
        c.setAutoCommit(false);
        execute(c, "INSERT INTO topics (id, name, root_node_id, updated_at) VALUES ('t', 'Recursion', 'r', 1)");
        execute(c, "INSERT INTO nodes (id, topic_id, title) VALUES ('r', 't', 'Recursion'), ('c', 't', 'Base case')");
        execute(c, "INSERT INTO edges (topic_id, from_node_id, to_node_id) VALUES ('t', 'r', 'c')");
        execute(c, "INSERT INTO messages (node_id, role, content, timestamp) VALUES ('c', 'USER', 'hi', 1)");
        c.commit();
        c.setAutoCommit(true);
    }


}