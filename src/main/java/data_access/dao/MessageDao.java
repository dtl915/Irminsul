package data_access.dao;

import java.sql.Connection;
import java.util.List;

import entity.Message;

public class MessageDao {

    public void addMessages(Connection c, String nodeId, List<Message> messages) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** oldest first */
    public List<Message> getMessagesByNode(Connection c, String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int countMessageByNode(Connection c, String nodeId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
