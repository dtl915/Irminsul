package use_case.gateway;

import entity.Conversation;
import entity.Message;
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
     * Appends a message to the conversation of the given node.
     *
     * @param nodeId the id of the node to which to append the message
     * @param message the message to append
     * @throws RepositoryException if it cannot be saved
     *                             (for example, the node no longer exists)
     */
    void appendMessage(String nodeId, Message message);
}
