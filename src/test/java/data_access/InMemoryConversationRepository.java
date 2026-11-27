package data_access;

import java.util.*;

import entity.Conversation;
import use_case.gateway.ConversationRepository;
import use_case.exceptions.RepositoryException;

public class InMemoryConversationRepository implements ConversationRepository {
    // Implementation of the ConversationRepository interface for in-memory storage
    private final Map<String, Conversation> conversationStorage = new HashMap<>();
    private final Set<String> deletedNodeIds = new HashSet<>();

    @Override 
    public Conversation loadConversation(String nodeId) {
        // Loads the conversation of the given node, oldest message first.
        // Returns an empty conversation if the node has no messages yet.
        Conversation savedConversation = conversationStorage.get(nodeId);
        if (savedConversation == null) {
            return new Conversation(nodeId); // Return an empty conversation if not found
        }
        return copy(savedConversation); 
    }

    @Override 
    public void saveConversation(Conversation conversation) {
        // Save the conversation.
        if (conversation == null) {
            throw new RepositoryException("Cannot save a null conversation.", null);
        }
        if (deletedNodeIds.contains(conversation.getNodeId())) {
            throw new RepositoryException("Cannot save conversation for deleted node: " + conversation.getNodeId(), null);
        }
        conversationStorage.put(conversation.getNodeId(), copy(conversation));
    }

    void deleteConversations(Set<String> nodeIds) {
        // Delete the conversations for the given node IDs from the in-memory storage 
        conversationStorage.keySet().removeAll(nodeIds);
        deletedNodeIds.addAll(nodeIds);
    }


    private static Conversation copy(Conversation conversation) {
        // Create a copy of the conversation to avoid exposing internal state
        return new Conversation(conversation.getNodeId(), conversation.getMessages());
    }
}
