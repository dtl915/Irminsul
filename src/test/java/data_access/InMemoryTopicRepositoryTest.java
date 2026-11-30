package data_access;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;

import java.util.*;


class InMemoryTopicRepositoryTest {

    private InMemoryConversationRepository conversations;
    private InMemoryTopicRepository repo;
    private ConceptNode root, prereq, child, grandchild;

    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        repo = new InMemoryTopicRepository(conversations);
    }

    // A small graph: root R, one prerequisite P, one child C. 
    private Topic sampleTopic(String name) {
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

    //Compare two topics for equality, ignoring lastUpdated time.
    private void assertSameGraph(Topic expected, Topic actual) {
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

    // ---------- empty repository ----------

    @Test
    void listTopicsIsEmptyAtFirst() {
        assertTrue(repo.listTopics().isEmpty());
    }

    @Test
    void loadingUnknownTopicThrows() {
        assertThrows(RepositoryException.class, () -> repo.loadTopic("none"));
    }

    @Test
    void getCurrentTopicBeforeAnyLoadThrows() {
        assertThrows(IllegalStateException.class, () -> repo.getCurrentTopic());
    }

    @Test
    void savingNullThrows() {
        assertThrows(RepositoryException.class, () -> repo.save(null));
    }


}