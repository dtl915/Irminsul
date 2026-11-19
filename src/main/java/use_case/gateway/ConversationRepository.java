package use_case.gateway;

import entity.Conversation;
import use_case.exceptions.RepositoryException;

public interface ConversationRepository {

    /**
     * Loads the conversation of the given node, oldest message first.
     * Returns an empty conversation if the node has no messages yet.
     *
     * @throws RepositoryException if the conversation cannot be read
     */
    Conversation loadConversation(String nodeId);

    /**
     * Saves the conversation. *
     * 
     * @throws RepositoryException if it cannot be saved
     *                             (for example, the node no longer exists)
     */
    void saveConversation(Conversation conversation);
}