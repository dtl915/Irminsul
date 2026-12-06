package data_access;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ConceptNode;
import entity.Conversation;
import entity.Message;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicSummary;

import java.time.Instant;
import java.util.List;
import java.util.Set;


class InMemoryTopicRepositoryTest {

    /** The conversations the repository keeps in step. */
    private InMemoryConversationRepository conversations;
    /** The repository under test. */
    private InMemoryTopicRepository repo;
    /** The sample graph's root, R. */
    private ConceptNode root;
    /** The root's prerequisite, P. */
    private ConceptNode prereq;
    /** The root's child, C. */
    private ConceptNode child;
    /** The child's child, D. */
    private ConceptNode grandchild;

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


    // ---------- save and load ----------

    @Test
    void saveThenLoadReturnsSameGraph() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        assertSameGraph(topic, repo.loadTopic(topic.getId()));
    }

    @Test
    void loadedTopicIsACopy() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        Topic loaded = repo.loadTopic(topic.getId());
        loaded.setName("Changed");        // not saved

        Topic again = repo.loadTopic(topic.getId());
        assertEquals("Recursion", again.getName());
    }

    @Test
    void savedTopicIsStoredAsACopy() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);
        topic.setName("Changed after save"); // not saved again

        assertEquals("Recursion", repo.loadTopic(topic.getId()).getName());
    }

    @Test
    void savingAgainUpdatesWithoutDuplicating() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);
        topic.setName("Recursion basics");
        repo.save(topic);

        assertEquals("Recursion basics", repo.loadTopic(topic.getId()).getName());
        assertEquals(1, repo.listTopics().size());
    }

    @Test
    void loadSetsTheCurrentTopic() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        Topic loaded = repo.loadTopic(topic.getId());
        assertSame(loaded, repo.getCurrentTopic());
    }


    // ---------- multiple topics ----------

    @Test
    void listTopicsShowsMostRecentlySavedFirst() {
        Topic a = sampleTopic("A");
        Topic b = sampleTopic("B");
        repo.save(a);
        repo.save(b);
        repo.save(a);   // A becomes the most recent

        List<TopicSummary> list = repo.listTopics();
        assertEquals(List.of(a.getId(), b.getId()), list.stream().map(TopicSummary::id).toList());
    }

    @Test
    void savingOneTopicLeavesAnotherUnchanged() {
        Topic a = sampleTopic("A");
        Topic b = sampleTopic("B");
        repo.save(a);
        repo.save(b);

        a.setName("A changed");
        repo.save(a);

        assertSameGraph(b, repo.loadTopic(b.getId()));
    }


    // ---------- deleting nodes ----------

    @Test
    void conversationChangesAreNotStoredUntilSaved() {
        Conversation chat = conversations.loadConversation("n1");
        chat.addMessage(Message.Role.USER, "not saved", Instant.ofEpochMilli(1));   // no save

        assertTrue(conversations.loadConversation("n1").isEmpty());
    }

    @Test
    void deletedNodesCanNoLongerReceiveMessages() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        repo.deleteNodes(Set.of(child.getId(), grandchild.getId()));

        assertThrows(RepositoryException.class, () -> conversations.appendMessage(child.getId(),
                new Message(Message.Role.USER, "too late", Instant.ofEpochMilli(1))));
    }


    @Test
    void deleteNodesRemovesNodesAndTheirEdges() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        repo.deleteNodes(Set.of(child.getId(), grandchild.getId()));

        Topic loaded = repo.loadTopic(topic.getId());
        assertEquals(2, loaded.getNodes().size());                    // root and prereq remain
        assertTrue(loaded.getEdges().stream()
                .noneMatch(e -> e.fromNodeId().equals(child.getId()) || e.toNodeId().equals(child.getId())));
    }

    @Test
    void deleteNodesAlsoDeletesTheirConversations() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);
        Conversation childNodeChat = conversations.loadConversation(child.getId());
        Conversation rootNodeChat = conversations.loadConversation(root.getId());
        childNodeChat.addMessage(Message.Role.USER, "hi", Instant.ofEpochMilli(1));
        conversations.appendMessage(child.getId(), childNodeChat.getMessages().get(0));
        rootNodeChat.addMessage(Message.Role.USER, "keep me", Instant.ofEpochMilli(2));
        conversations.appendMessage(root.getId(), rootNodeChat.getMessages().get(0));

        repo.deleteNodes(Set.of(child.getId(), grandchild.getId()));

        assertTrue(conversations.loadConversation(child.getId()).isEmpty());
        assertEquals(1, conversations.loadConversation(root.getId()).getMessages().size());
    }

    @Test
    void deletingTheRootThrowsAndChangesNothing() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        assertThrows(RepositoryException.class, () -> repo.deleteNodes(Set.of(root.getId())));
        assertSameGraph(topic, repo.loadTopic(topic.getId()));
    }

    @Test
    void deletionThatDisconnectsTheGraphThrowsAndChangesNothing() {
        Topic topic = sampleTopic("Recursion");
        repo.save(topic);

        // Deleting only C leaves D cut off from the root.
        assertThrows(RepositoryException.class, () -> repo.deleteNodes(Set.of(child.getId())));
        assertSameGraph(topic, repo.loadTopic(topic.getId()));
    }

}
