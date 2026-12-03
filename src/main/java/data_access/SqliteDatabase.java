package data_access;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.sql.*;
import java.util.*;

import use_case.exceptions.RepositoryException;
import java.io.IOException;

/**
 * Opens connections to the SQLite file and creates the tables on first use.
 * Every DAO and repository gets its connections from openConnection().
 */
public class SqliteDatabase {

    // The schema version this code expects. Must match the last line of schema.sql. 
    private static final int SCHEMA_VERSION = 1;
    private static final String SCHEMA_RESOURCE = "/db/schema.sql";

    // The JDBC URL, e.g. "jdbc:sqlite:/home/me/.irminsul/irminsul.db". 
    private final String url;


    /**
     * Prepares the database file, creating the tables if the file is new.
     *
     * @param dbFile where the database lives, e.g. ~/.irminsul/irminsul.db
     * @throws RepositoryException if the file can't be created or opened,
     *                             or has an unknown schema version
     */
    public SqliteDatabase(Path dbFile) {
        try {
            Files.createDirectories(dbFile.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new RepositoryException("Couldn't create database folder", e);
        }
        url = "jdbc:sqlite:" + dbFile.toAbsolutePath();
        initializeIfNeeded();
    }

    // Opens a new connection with foreign keys switched on.
    public Connection openConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement statement = c.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) {
            c.close();
            throw e;
        }
        return c;
    }


    // Creates the tables on a brand-new file; checks the version on an existing one. 
    private void initializeIfNeeded() {
        try (Connection c = openConnection()) {
            int version = readUserVersion(c);
            if (version == 0) {
                applySchema(c);
            } else if (version != SCHEMA_VERSION) {
                throw new RepositoryException("Unsupported database version " + version, null);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't open the database", e);
        }
    }

    // Reads PRAGMA user_version.
    private static int readUserVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("PRAGMA user_version")) {
            if (rs.next()) {
                return rs.getInt(1);
            } else {
                throw new SQLException("PRAGMA user_version returned no row");
            }
        }
    }

    // Runs every statement of schema.sql in one transaction. 
    private static void applySchema(Connection connection) throws SQLException {
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            for (String sql : readSchemaStatements()) {
                statement.execute(sql);
            }
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    // Loads schema.sql from the classpath and splits it into single statements.
    private static List<String> readSchemaStatements() {
        String text;
        try (InputStream schema = SqliteDatabase.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (schema == null) {
                throw new RepositoryException("Couldn't find schema file", null);
            }
            text = new String(schema.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RepositoryException("Couldn't read schema file", e);
        }

        StringBuilder withoutComments = new StringBuilder();
        for (String line : text.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line + '\n');
            }
        }

        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            if (!part.isBlank()) {
                statements.add(part.trim());
            }
        }
        return statements;
    }
}