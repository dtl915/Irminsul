package use_case.gateway;

import entity.Conversation;
import use_case.exceptions.RepositoryException;

/**
 * Gateway for persisting the conversation attached to each node.
 */
public interface ConversationRepository {

    /**
     * Loads the conversation of the given node, oldest message first.
     * Returns an empty conversation if the node has no messages yet.
     *
     * @param nodeId the id of the node whose conversation to load
     * @return the node's conversation
     * @throws RepositoryException if the conversation cannot be read
     */
    Conversation loadConversation(String nodeId);

    /**
     * Saves the conversation.
     *
     * @param conversation the conversation to save
     * @throws RepositoryException if it cannot be saved
     *                             (for example, the node no longer exists)
     */
    void saveConversation(Conversation conversation);
}