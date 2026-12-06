package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import use_case.exceptions.RepositoryException;


class SqliteDatabaseTest {

    /** A folder for this test's database. */
    @TempDir
    private Path tempDir;

    private Path dbFile() {
        return tempDir.resolve("test.db");
    }

    /**
     * Runs a query that returns one integer, e.g. a count or a PRAGMA.
     *
     * @param c   the connection
     * @param sql the query
     * @return the integer
     * @throws SQLException if the query fails
     */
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

    /**
     * Inserts a topic "t" with root "r" and child "c", linked by an edge, with one message on "c".
     *
     * @param c the connection
     * @throws SQLException if an insert fails
     */
    private static void insertSampleTopic(Connection c) throws SQLException {
        c.setAutoCommit(false);
        execute(c, "INSERT INTO topics (id, topic_name, root_node_id, updated_at) VALUES ('t', 'Recursion', 'r', 1)");
        execute(c, "INSERT INTO nodes (id, topic_id, title) VALUES ('r', 't', 'Recursion'), ('c', 't', 'Base case')");
        execute(c, "INSERT INTO edges (topic_id, from_node_id, to_node_id) VALUES ('t', 'r', 'c')");
        execute(c, "INSERT INTO messages (node_id, sender_role, content, sent_at) VALUES ('c', 'USER', 'hi', 1)");
        c.commit();
        c.setAutoCommit(true);
    }


    // ---------- first start ----------

    @Test
    void createsAllFourTables() throws SQLException {
        SqliteDatabase db = new SqliteDatabase(dbFile());

        Set<String> tables = new HashSet<>();
        try (Connection c = db.openConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }
        assertTrue(tables.containsAll(Set.of("topics", "nodes", "edges", "messages")));
    }

    @Test
    void createsTheIndexes() throws SQLException {
        SqliteDatabase db = new SqliteDatabase(dbFile());

        try (Connection c = db.openConnection()) {
            assertEquals(3, queryInt(c,
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name LIKE 'idx_%'"));
        }
    }

    @Test
    void setsSchemaVersionToOne() throws SQLException {
        SqliteDatabase db = new SqliteDatabase(dbFile());

        try (Connection c = db.openConnection()) {
            assertEquals(1, queryInt(c, "PRAGMA user_version"));
        }
    }

    @Test
    void createsMissingParentFolders() {
        Path nested = tempDir.resolve("a/b/c/test.db");

        new SqliteDatabase(nested);

        assertTrue(Files.exists(nested));
    }


    // ---------- connections ----------

    @Test
    void foreignKeysAreOnForEveryConnection() throws SQLException {
        SqliteDatabase db = new SqliteDatabase(dbFile());

        try (Connection first = db.openConnection(); Connection second = db.openConnection()) {
            assertEquals(1, queryInt(first, "PRAGMA foreign_keys"));
            assertEquals(1, queryInt(second, "PRAGMA foreign_keys"));
        }
    }

    @Test
    void deletingANodeCascadesToItsEdgesAndMessages() throws SQLException {
        SqliteDatabase db = new SqliteDatabase(dbFile());

        try (Connection c = db.openConnection()) {
            insertSampleTopic(c);
            execute(c, "DELETE FROM nodes WHERE id = 'c'");

            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM edges"));
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM messages"));
        }
    }


        // ---------- reopening ----------

    @Test
    void reopeningAnExistingFileKeepsItsData() throws SQLException {
        try (Connection c = new SqliteDatabase(dbFile()).openConnection()) {
            insertSampleTopic(c);
        }

        SqliteDatabase reopened = new SqliteDatabase(dbFile());   // must not re-run the schema

        try (Connection c = reopened.openConnection()) {
            assertEquals(2, queryInt(c, "SELECT COUNT(*) FROM nodes"));
            assertEquals(1, queryInt(c, "PRAGMA user_version"));
        }
    }

    @Test
    void rejectsAFileWithAnUnknownVersion() throws SQLException {
        try (Connection c = new SqliteDatabase(dbFile()).openConnection()) {
            execute(c, "PRAGMA user_version = 2");
        }

        assertThrows(RepositoryException.class, () -> new SqliteDatabase(dbFile()));
    }

}
