package data_access;

import java.sql.Connection;

import data_access.dao.MessageDao;
import data_access.dao.NodeDao;
import data_access.dao.TopicDao;
import entity.Conversation;
import entity.Message;
import use_case.gateway.ConversationRepository;

public class JdbcConversationRepository implements ConversationRepository {

    private final Connection connection;
    private final TopicDao topicDao;
    private final NodeDao nodeDao;
    private final MessageDao messageDao;

    public JdbcConversationRepository(Connection connection) {
        this.connection = connection;
        topicDao = new TopicDao(connection);
        nodeDao = new NodeDao(connection);
        messageDao = new MessageDao(connection);
    }

    @Override
    public Conversation loadConversation(String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void appendMessage(String nodeId, Message message) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
