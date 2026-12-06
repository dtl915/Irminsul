package data_access;

import java.sql.Connection;
import java.sql.SQLException;

import data_access.dao.MessageDao;
import data_access.dao.NodeDao;
import data_access.dao.TopicDao;
import entity.Conversation;
import entity.Message;
import use_case.gateway.ConversationRepository;
import use_case.exceptions.RepositoryException;

import java.util.List;


public final class JdbcConversationRepository implements ConversationRepository {

    /** The database the conversations are stored in. */
    private final SqliteDatabase database;
    /** Reads and writes the topics table. */
    private final TopicDao topicDao = new TopicDao();
    /** Reads and writes the nodes table. */
    private final NodeDao nodeDao = new NodeDao();
    /** Reads and writes the messages table. */
    private final MessageDao messageDao = new MessageDao();

    /**
     * Creates the repository.
     *
     * @param database the database to read and write
     */
    public JdbcConversationRepository(SqliteDatabase database) {
        this.database = database;
    }

    /** The node's conversation, oldest message first; empty if it has no messages. */
    @Override
    public Conversation loadConversation(String nodeId) {
        try (Connection conn = database.openConnection()) {
            List<Message> messages = messageDao.getMessagesByNode(conn, nodeId);
            return new Conversation(nodeId, messages);
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't load the conversation", e);
        }
    }

    @Override
    public void appendMessage(String nodeId, Message message) {
        if (nodeId == null || message == null) {
            throw new RepositoryException("Node ID and message cannot be null");
        }
        try (Connection conn = database.openConnection()) {
            conn.setAutoCommit(false);
            try {
                String topicId = nodeDao.getTopicIdByNode(conn, nodeId)
                        .orElseThrow(() -> new RepositoryException("Node not found: " + nodeId));
                messageDao.appendMessage(conn, nodeId, message);
                topicDao.touch(conn, topicId, message.timestamp());
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Couldn't append the message", e);
        }
    }

}
