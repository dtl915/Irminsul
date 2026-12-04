package data_access;

import java.util.*;

import entity.Conversation;
import entity.Message;
import use_case.gateway.ConversationRepository;
import use_case.exceptions.RepositoryException;

/**
 * {@link ConversationRepository} kept in memory: nothing survives a restart. The
 * app uses it until {@link JdbcConversationRepository} is implemented; tests use it too.
 */
public class InMemoryConversationRepository implements ConversationRepository {
    // Implementation of the ConversationRepository interface for in-memory storage
    private final Map<String, List<Message>> conversationStorage = new HashMap<>();
    private final Set<String> knownNodeIds = new HashSet<>();

    @Override
    public Conversation loadConversation(String nodeId) {
        // Loads the conversation of the given node, oldest message first.
        // Returns an empty conversation if the node has no messages yet.
        List<Message> savedMessages = conversationStorage.get(nodeId);
        if (savedMessages == null) {
            return new Conversation(nodeId); // Return an empty conversation if not found
        }
        return new Conversation(nodeId, savedMessages);
    }

    @Override
    public void appendMessage(String nodeId, Message message) {
        // Append a message to the conversation of the given node.
        if (nodeId == null || message == null) {
            throw new RepositoryException("Node ID and message cannot be null.", null);
        }
        if (!knownNodeIds.contains(nodeId)) {
            throw new RepositoryException("Cannot add message to unknown node: " + nodeId, null);
        }
        conversationStorage.computeIfAbsent(nodeId, k -> new ArrayList<>()).add(message);
    }

    public void registerNodes(Set<String> nodeIds) {
        // Register a new node ID to allow conversations to be stored for it
        knownNodeIds.addAll(nodeIds);
    }

    void deleteConversations(Set<String> nodeIds) {
        // Delete the conversations for the given node IDs from the in-memory storage
        conversationStorage.keySet().removeAll(nodeIds);
        knownNodeIds.removeAll(nodeIds);
    }
}
