package data_access.dao;

import java.sql.*;
import java.util.*;

import entity.Message;
import entity.Message.Role;
import java.time.Instant;

public class MessageDao {

    private static final String ADD_MESSAGE = """
            INSERT INTO messages (node_id, sender_role, content, sent_at)
            VALUES (?, ?, ?, ?)
            """;

    private static final String GET_MESSAGES_BY_NODE = """
            SELECT sender_role, content, sent_at
            FROM messages
            WHERE node_id = ?
            ORDER BY id ASC
            """;

    private static final String COUNT_MESSAGES_BY_NODE = """
            SELECT COUNT(*) AS message_count
            FROM messages
            WHERE node_id = ?
            """;

    /**
     * Adds a message to a node's conversation.
     *
     * @param conn    an open connection
     * @param nodeId  the node the conversation belongs to
     * @param message the message to store
     * @throws SQLException if the insert fails
     */
    public void appendMessage(Connection conn, String nodeId, Message message) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(ADD_MESSAGE)) {
            s.setString(1, nodeId);
            s.setString(2, message.role().name());
            s.setString(3, message.content());
            s.setLong(4, message.timestamp().toEpochMilli());
            s.executeUpdate();
        }
    }

    /** oldest first */
    public List<Message> getMessagesByNode(Connection conn, String nodeId) throws SQLException {
        List<Message> messages = new ArrayList<>();
        try (PreparedStatement s = conn.prepareStatement(GET_MESSAGES_BY_NODE)) {
            s.setString(1, nodeId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    Role senderRole = Role.valueOf(rs.getString("sender_role"));
                    String content = rs.getString("content");
                    Instant sentAt = Instant.ofEpochMilli(rs.getLong("sent_at"));
                    messages.add(new Message(senderRole, content, sentAt));
                }
            }
        }
        return messages;
    }

    /**
     * Counts the messages in a node's conversation.
     *
     * @param conn   an open connection
     * @param nodeId the node's id
     * @return the number of messages, 0 if there are none
     * @throws SQLException if the query fails
     */
    public int countMessagesByNode(Connection conn, String nodeId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(COUNT_MESSAGES_BY_NODE)) {
            s.setString(1, nodeId);
            try (ResultSet rs = s.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("message_count");
                }
            }
        }
        return 0;
    }
}
