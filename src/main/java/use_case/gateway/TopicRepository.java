package use_case.gateway;

import java.util.List;
import java.util.Set;

import entity.Topic;
import use_case.exceptions.RepositoryException;

/**
 * Gateway for persisting topics together with their nodes and edges, and for
 * tracking which topic is currently displayed.
 */
public interface TopicRepository {

    /**
     * Lists all saved topics.
     *
     * @return summaries of all saved topics, most recently updated first
     * @throws RepositoryException if it can't be read or doesn't exist
     */
    List<TopicSummary> listTopics();

    /**
     * Reads the topic from storage.
     *
     * @param topicId the id of the topic to load
     * @return the topic
     * @throws RepositoryException if it can't be read or doesn't exist
     */
    Topic loadTopic(String topicId);

    /**
     * Returns the current (displayed) topic, from memory.
     *
     * @return the current topic
     * @throws IllegalStateException if no topic is open
     */
    Topic getCurrentTopic();

    /**
     * Inserts or updates the topic, its nodes and edges.
     *
     * @param topic the topic to save
     * @throws RepositoryException if the topic cannot be saved
     */
    void save(Topic topic);

    /**
     * Deletes these nodes with their edges and conversations, in one transaction.
     *
     * @param nodeIds the ids of the nodes to delete
     * @throws RepositoryException if the nodes cannot be deleted
     */
    void deleteNodes(Set<String> nodeIds);
}