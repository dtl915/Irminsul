package use_case.gateway;

import java.util.List;
import java.util.Set;

import entity.Topic;
import use_case.exceptions.RepositoryException;

public interface TopicRepository {

    /** Summaries of all saved topics, most recently updated first. */
    List<TopicSummary> listTopics();

    /**
     * Reads the topic from storage and makes it the current (displayed) topic.
     * 
     * @throws RepositoryException if it can't be read or doesn't exist
     */
    Topic loadTopic(String topicId);

    /**
     * The current (displayed) topic, from memory.
     * 
     * @throws IllegalStateException if no topic is open
     */
    Topic getCurrentTopic();

    /** Inserts or updates the topic, its nodes and edges; makes it current. */
    void save(Topic topic);

    /**
     * Deletes these nodes with their edges and conversations, in one transaction.
     */
    void deleteNodes(Set<String> nodeIds);
}