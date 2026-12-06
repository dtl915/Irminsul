package data_access.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import entity.Message;
import entity.Message.Role;
import java.time.Instant;

public class MessageDao {

    /** Adds a message to a node's conversation. */
    private static final String ADD_MESSAGE = """
            INSERT INTO messages (node_id, sender_role, content, sent_at)
            VALUES (?, ?, ?, ?)
            """;

    /** Reads a node's messages, oldest first. */
    private static final String GET_MESSAGES_BY_NODE = """
            SELECT sender_role, content, sent_at
            FROM messages
            WHERE node_id = ?
            ORDER BY id ASC
            """;

    /** Counts a node's messages. */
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
            int param = 1;
            s.setString(param++, nodeId);
            s.setString(param++, message.role().name());
            s.setString(param++, message.content());
            s.setLong(param++, message.timestamp().toEpochMilli());
            s.executeUpdate();
        }
    }

    /**
     * Lists a node's messages, oldest first.
     *
     * @param conn   the connection to read through
     * @param nodeId the node whose conversation to read
     * @return the messages
     * @throws SQLException if the query fails
     */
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
