package data_access;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.Instant;

import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import entity.Topic;
import entity.ConceptNode;
import entity.Edge;
import use_case.exceptions.RepositoryException;

/**
 * {@link TopicRepository} kept in memory, for tests: nothing survives a
 * restart. The app uses {@link JdbcTopicRepository}.
 */
public class InMemoryTopicRepository implements TopicRepository {
    // Implementation of the TopicRepository interface for in-memory storage
    /** The saved topics, by id. */
    private final Map<String, Topic> topics = new HashMap<>();
    /** When each topic was last saved. */
    private final Map<String, Instant> lastUpdated = new HashMap<>();
    /** The conversations, kept in step with the saved nodes. */
    private final InMemoryConversationRepository conversations;
    /** The topic loaded or saved last, or null. */
    private Topic currentTopic;
    /** The time of the last save; each save gets a later one. */
    private Instant lastUpdateTime = Instant.EPOCH;

    /**
     * Creates an empty repository.
     *
     * @param conversations the conversation store to keep in step with saved nodes
     */
    public InMemoryTopicRepository(InMemoryConversationRepository conversations) {
        this.conversations = conversations;
    }

    /** Lists the saved topics, most recently updated first; subclasses may override to fail. */
    @Override
    public List<TopicSummary> listTopics() {
        // Implementation for listing topics
        List<TopicSummary> summaries = new ArrayList<>();
        for (Topic topic : topics.values()) {
            if (topic == null) {
                throw new RepositoryException("Topic is null", null);
            }
            summaries.add(new TopicSummary(topic.getId(), topic.getName(), lastUpdated.get(topic.getId())));
        }
        summaries.sort(Comparator.comparing(TopicSummary::updatedAt).reversed());
        return summaries;
    }

    /** Loads a saved topic and makes it current; subclasses may override to fail. */
    @Override
    public Topic loadTopic(String topicId) {
        // Implementation for loading a topic
        Topic topic = topics.get(topicId);
        if (topic == null) {
            throw new RepositoryException("No topic with ID: " + topicId, null);
        }
        currentTopic = copy(topic);
        return currentTopic;
    }

    /** Returns the topic loaded last; subclasses may override to fail. */
    @Override
    public Topic getCurrentTopic() {
        // Implementation for getting the current topic
        if (currentTopic == null) {
            throw new IllegalStateException("No topic is open");
        }
        return currentTopic;
    }

    /** Saves the topic; subclasses may override to fail. */
    @Override
    public void save(Topic topic) {
        // Implementation for saving a topic
        if (topic == null) {
            throw new RepositoryException("Topic must not be null", null);
        }
        Set<String> newIds = nodeIds(topic);
        Topic previous = topics.get(topic.getId());
        if (previous != null) {
            Set<String> deletedIds = new HashSet<>(nodeIds(previous));
            deletedIds.removeAll(newIds);
            conversations.deleteConversations(deletedIds);
        }
        conversations.registerNodes(newIds);
        topics.put(topic.getId(), copy(topic));
        lastUpdated.put(topic.getId(), nextTime());
        currentTopic = topic;
    }

    /** Deletes the nodes from the stored topics; subclasses may override to fail. */
    @Override
    public void deleteNodes(Set<String> nodeIds) {
        // Implementation for deleting nodes
        for (Topic savedTopic : topics.values()) {
            if (nodeIds.contains(savedTopic.getRootNodeId())) {
                throw new RepositoryException("Cannot delete root node of topic: " + savedTopic.getId(), null);
            }
        }
        Map<String, Topic> updatedTopics = new HashMap<>();
        for (Topic savedTopic : topics.values()) {
            if (savedTopic.getNodes().stream().anyMatch(n -> nodeIds.contains(n.getId()))) {
                updatedTopics.put(savedTopic.getId(), deleted(savedTopic, nodeIds));
            }
        }
        topics.putAll(updatedTopics);
        conversations.deleteConversations(nodeIds);
    }

    private static Set<String> nodeIds(Topic topic) {
        // Get the set of node IDs in the topic
        Set<String> ids = new HashSet<>();
        for (ConceptNode node : topic.getNodes()) {
            ids.add(node.getId());
        }
        return ids;
    }

    private static Topic copy(Topic topic) {
        // Create a deep copy of the topic to prevent external modifications
        List<ConceptNode> copiedNodes = new ArrayList<>();
        for (ConceptNode node : topic.getNodes()) {
            copiedNodes.add(copy(node));
        }
        return new Topic(topic.getId(), topic.getName(), topic.getRootNodeId(), copiedNodes, topic.getEdges());
    }

    private static ConceptNode copy(ConceptNode node) {
        // Create a deep copy of the concept node to prevent external modifications
        return new ConceptNode(node.getId(), node.getTitle(), node.getOverview(), node.getState(), node.isExpanded());
    }

    private Instant nextTime() {
        // Generate a new timestamp for last updated
        Instant now = Instant.now();
        if (!now.isAfter(lastUpdateTime)) {
            now = lastUpdateTime.plusNanos(1);
        }
        lastUpdateTime = now;
        return now;
    }

    private static Topic deleted(Topic topic, Set<String> nodeIds) {
        // Create a new topic with the specified nodes deleted
        List<ConceptNode> nodes = new ArrayList<>();
        for (ConceptNode n : topic.getNodes()) {
            if (!nodeIds.contains(n.getId())) {
                nodes.add(n);
            }
        }

        List<Edge> edges = new ArrayList<>();
        for (Edge e : topic.getEdges()) {
            if (!nodeIds.contains(e.fromNodeId()) && !nodeIds.contains(e.toNodeId())) {
                edges.add(e);
            }
        }

        try {
            return new Topic(topic.getId(), topic.getName(), topic.getRootNodeId(), nodes, edges);
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("Deleting these nodes breaks the topic", e);
        }
    }

}
