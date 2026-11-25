package entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class Conversation {
    private final String nodeId;
    private List<Message> messages;

    public Conversation(String nodeId) {
        if (nodeId == null) {
            throw new IllegalArgumentException("nodeId is empty");
        }

        this.nodeId = nodeId;
        this.messages = new ArrayList<>();
    }

    public Conversation(String nodeId, List<Message> messages) {
        if (nodeId == null) {
            throw new IllegalArgumentException("nodeId or messages is empty");
        }
        this.nodeId = nodeId;
        this.messages = new ArrayList<>(messages);
    }

    public String getNodeId() {
        return nodeId;
    }

    public List<Message> getMessages() {
        return List.copyOf(messages);
    }

    public boolean isEmpty() {
        return messages.isEmpty();
    }

    public void addMessage(Message.Role role, String content, Instant timestamp) {
        if (role == null || content == null || timestamp == null) {
            throw new IllegalArgumentException("field is empty");
        }
        Message message = new Message(role, content, timestamp);
        messages.add(message);
    }
}
