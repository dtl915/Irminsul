package data_access.dao;

import java.sql.*;
import java.util.*;

import entity.Message;

public class MessageDao {

    private static final String ADD_MESSAGE = """
            INSERT INTO messages (node_id, sender_role, content, sent_at)
            VALUES (?, ?, ?, ?)
            """;

    private static final String GET_MESSAGES_BY_NODE = """
            SELECT sender_role, content, sent_at
            FROM messages
            WHERE node_id = ?
            ORDER BY sent_at ASC
            """;

    private static final String COUNT_MESSAGES_BY_NODE = """
            SELECT COUNT(*) AS message_count
            FROM messages
            WHERE node_id = ?
            """;

    public void appendMessage(Connection conn, String nodeId, Message message) throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** oldest first */
    public List<Message> getMessagesByNode(String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int countMessagesByNode(String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
