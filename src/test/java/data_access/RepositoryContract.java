package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.ConceptNode;
import entity.Topic;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import use_case.gateway.ConversationRepository;
import use_case.gateway.TopicRepository;

/** Setup shared by the topic and conversation contract tests. */
abstract class RepositoryContract {

    /**
     * The two repositories under test, created together so they share one store.
     *
     * @param topics        the topic repository
     * @param conversations the conversation repository
     */
    protected record Repositories(TopicRepository topics, ConversationRepository conversations) {
    }

    /** The topic repository under test. */
    private TopicRepository topics;
    /** The conversation repository under test. */
    private ConversationRepository conversations;

    // Sample graph:  P -> R -> C -> D   (P is the root's prerequisite)
    /** The sample graph's root, R. */
    private ConceptNode root;
    /** The root's prerequisite, P. */
    private ConceptNode prereq;
    /** The root's child, C. */
    private ConceptNode child;
    /** The child's child, D. */
    private ConceptNode grandchild;

    /**
     * Returns the topic repository under test.
     *
     * @return the topic repository under test
     */
    protected TopicRepository topics() {
        return topics;
    }

    /**
     * Returns the conversation repository under test.
     *
     * @return the conversation repository under test
     */
    protected ConversationRepository conversations() {
        return conversations;
    }

    /**
     * Returns the sample graph's root, R.
     *
     * @return the sample graph's root, R
     */
    protected ConceptNode root() {
        return root;
    }

    /**
     * Returns the root's prerequisite, P.
     *
     * @return the root's prerequisite, P
     */
    protected ConceptNode prereq() {
        return prereq;
    }

    /**
     * Returns the root's child, C.
     *
     * @return the root's child, C
     */
    protected ConceptNode child() {
        return child;
    }

    /**
     * Returns the child's child, D.
     *
     * @return the child's child, D
     */
    protected ConceptNode grandchild() {
        return grandchild;
    }

    /**
     * Each implementation's test class returns fresh, empty repositories.
     *
     * @return the repositories
     */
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

    /**
     * Compares field by field (ConceptNode.equals only compares IDs).
     *
     * @param expected the topic that was saved
     * @param actual   the topic that was loaded
     */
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
