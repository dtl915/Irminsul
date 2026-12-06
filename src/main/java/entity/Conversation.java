package entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class Conversation {
    /** The id of the node the conversation is about. */
    private final String nodeId;
    /** The messages, oldest first. */
    private List<Message> messages;

    /**
     * Creates an empty conversation.
     *
     * @param nodeId the id of the node the conversation is about
     * @throws IllegalArgumentException if the node id is null
     */
    public Conversation(String nodeId) {
        if (nodeId == null) {
            throw new IllegalArgumentException("nodeId is empty");
        }

        this.nodeId = nodeId;
        this.messages = new ArrayList<>();
    }

    /**
     * Creates a conversation with messages already in it, such as one loaded from storage.
     *
     * @param nodeId   the id of the node the conversation is about
     * @param messages the messages, oldest first; copied
     * @throws IllegalArgumentException if the node id is null
     */
    public Conversation(String nodeId, List<Message> messages) {
        if (nodeId == null) {
            throw new IllegalArgumentException("nodeId or messages is empty");
        }
        this.nodeId = nodeId;
        this.messages = new ArrayList<>(messages);
    }

    /**
     * Returns the id of the node the conversation is about.
     *
     * @return the node id
     */
    public String getNodeId() {
        return nodeId;
    }

    /**
     * Returns the messages, oldest first.
     *
     * @return an unmodifiable copy of the messages
     */
    public List<Message> getMessages() {
        return List.copyOf(messages);
    }

    /**
     * Tells whether nothing has been said yet.
     *
     * @return true if there are no messages
     */
    public boolean isEmpty() {
        return messages.isEmpty();
    }

    /**
     * Adds a message at the end of the conversation.
     *
     * @param role      who wrote it
     * @param content   the message text
     * @param timestamp when it was written
     * @throws IllegalArgumentException if any argument is null
     */
    public void addMessage(Message.Role role, String content, Instant timestamp) {
        if (role == null || content == null || timestamp == null) {
            throw new IllegalArgumentException("field is empty");
        }
        Message message = new Message(role, content, timestamp);
        messages.add(message);
    }
}
