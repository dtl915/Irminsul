package data_access;

import static org.junit.jupiter.api.Assertions.*;

import entity.ConceptNode;
import entity.Topic;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import use_case.gateway.ConversationRepository;      
import use_case.gateway.TopicRepository;             

/** Setup shared by the topic and conversation contract tests. */
abstract class RepositoryContract {

    /** The two repositories under test, created together so they share one store. */
    protected record Repositories(TopicRepository topics, ConversationRepository conversations) {}

    protected TopicRepository topics;
    protected ConversationRepository conversations;

    // Sample graph:  P -> R -> C -> D   (P is the root's prerequisite)
    protected ConceptNode root, prereq, child, grandchild;

    /** Each implementation's test class returns fresh, empty repositories. */
    protected abstract Repositories createRepositories();

    @BeforeEach
    void setUpRepositories() {
        Repositories repos = createRepositories();
        topics = repos.topics();
        conversations = repos.conversations();
    }

    protected Topic sampleTopic(String name) {
        root = new ConceptNode(name);
        prereq = new ConceptNode("Prerequisite");
        child = new ConceptNode("Child");
        grandchild = new ConceptNode("Grandchild");
        Topic topic = new Topic(name, root);
        topic.addPrereq(root.getId(), prereq);
        topic.addChild(root.getId(), child);
        topic.addChild(child.getId(), grandchild);
        return topic;
    }

    /** Compares field by field (ConceptNode.equals only compares IDs). */
    protected static void assertSameGraph(Topic expected, Topic actual) {
        assertEquals(expected.getId(), actual.getId());
        assertEquals(expected.getName(), actual.getName());
        assertEquals(expected.getRootNodeId(), actual.getRootNodeId());
        assertEquals(Set.copyOf(expected.getEdges()), Set.copyOf(actual.getEdges()));
        assertEquals(expected.getNodes().size(), actual.getNodes().size());
        for (ConceptNode n : expected.getNodes()) {
            ConceptNode m = actual.getNode(n.getId());
            assertEquals(n.getTitle(), m.getTitle());
            assertEquals(n.getOverview(), m.getOverview());
            assertEquals(n.getState(), m.getState());
            assertEquals(n.isExpanded(), m.isExpanded());
        }
    }
}