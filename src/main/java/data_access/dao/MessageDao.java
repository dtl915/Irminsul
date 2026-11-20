package data_access.dao;

import java.sql.Connection;
import java.util.List;

import entity.Message;

public class MessageDao {

    private final Connection connection;

    public MessageDao(Connection connection) {
        this.connection = connection;
    }

    public void addMessages(String nodeId, List<Message> messages) {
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
