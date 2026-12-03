package data_access;

import java.nio.file.Files;
import java.nio.file.Path;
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

    /**
     * Opens a new connection with foreign keys switched on.
     * The caller must close it (use try-with-resources).
     */
    public Connection openConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement statement = c.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) {
            c.close();
            throw e;}
        return c;
    }


}