package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import entity.Message;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicSummary;

import java.time.Instant;
import java.util.List;
import java.util.Set;


/** Behaviour every TopicRepository must have. */
abstract class TopicRepositoryContractTest extends RepositoryContract {

    private static Message message(String content, long millis) {
        return new Message(Message.Role.USER, content, Instant.ofEpochMilli(millis));
    }

    // ---------- empty repository ----------

    @Test
    void listTopicsIsEmptyAtFirst() {
        assertTrue(topics().listTopics().isEmpty());
    }

    @Test
    void loadingAnUnknownTopicThrows() {
        assertThrows(RepositoryException.class, () -> topics().loadTopic("no-such-topic"));
    }

    @Test
    void getCurrentTopicBeforeAnyLoadOrSaveThrows() {
        assertThrows(IllegalStateException.class, () -> topics().getCurrentTopic());
    }

    @Test
    void savingNullThrows() {
        assertThrows(RepositoryException.class, () -> topics().save(null));
    }

    // ---------- save and load ----------

    @Test
    void saveThenLoadReturnsTheSameGraph() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);

        assertSameGraph(topic, topics().loadTopic(topic.getId()));
    }

    @Test
    void changesAreNotStoredUntilSaved() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);

        Topic loaded = topics().loadTopic(topic.getId());
        loaded.getNode(root().getId()).setTitle("Changed");              // not saved

        assertEquals("Recursion", topics().loadTopic(topic.getId()).getNode(root().getId()).getTitle());
    }

    @Test
    void savingAgainUpdatesWithoutDuplicating() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);
        topic.getNode(root().getId()).setTitle("Recursion basics");
        topics().save(topic);

        assertEquals("Recursion basics", topics().loadTopic(topic.getId()).getNode(root().getId()).getTitle());
        assertEquals(1, topics().listTopics().size());
    }

    @Test
    void saveAndLoadBothSetTheCurrentTopic() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);
        assertEquals(topic.getId(), topics().getCurrentTopic().getId());

        Topic loaded = topics().loadTopic(topic.getId());
        assertSame(loaded, topics().getCurrentTopic());
    }

    // ---------- several topics ----------

    @Test
    void savingOneTopicLeavesAnotherUnchanged() {
        Topic a = sampleTopic("A");
        Topic b = sampleTopic("B");
        topics().save(a);
        topics().save(b);

        a.getNode(a.getRootNodeId()).setTitle("A changed");
        topics().save(a);

        assertSameGraph(b, topics().loadTopic(b.getId()));
    }

    @Test
    void listTopicsShowsTheMostRecentlySavedFirst() throws InterruptedException {
        Topic older = sampleTopic("Older");
        topics().save(older);
        Thread.sleep(5);                     // so the two saves get different timestamps
        Topic newer = sampleTopic("Newer");
        topics().save(newer);

        List<String> ids = topics().listTopics().stream().map(TopicSummary::id).toList();   // CHECK accessor
        assertEquals(List.of(newer.getId(), older.getId()), ids);
    }

    // ---------- conversations survive saves ----------

    @Test
    void savingTwiceKeepsMessages() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);
        conversations().appendMessage(child().getId(), message("keep me", 1));

        topics().save(topic);
        topics().save(topic);

        assertEquals(1, conversations().loadConversation(child().getId()).getMessages().size());
    }

    @Test
    void removingANodeAndSavingDeletesItsMessagesOnly() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);
        conversations().appendMessage(grandchild().getId(), message("bye", 1));
        conversations().appendMessage(root().getId(), message("keep", 2));

        topic.removeNode(grandchild().getId());
        topics().save(topic);

        assertTrue(conversations().loadConversation(grandchild().getId()).isEmpty());
        assertEquals(1, conversations().loadConversation(root().getId()).getMessages().size());
    }

    // ---------- deleteNodes ----------

    @Test
    void deleteNodesRemovesNodesEdgesAndMessages() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);
        conversations().appendMessage(child().getId(), message("bye", 1));

        topics().deleteNodes(Set.of(child().getId(), grandchild().getId()));

        Topic loaded = topics().loadTopic(topic.getId());
        assertEquals(2, loaded.getNodes().size());                     // root and prereq remain
        assertTrue(loaded.getEdges().stream().noneMatch(e ->
                e.fromNodeId().equals(child().getId()) || e.toNodeId().equals(child().getId())));
        assertTrue(conversations().loadConversation(child().getId()).isEmpty());
    }

    @Test
    void deletingTheRootThrowsAndChangesNothing() {
        Topic topic = sampleTopic("Recursion");
        topics().save(topic);

        assertThrows(RepositoryException.class, () -> topics().deleteNodes(Set.of(root().getId())));
        assertSameGraph(topic, topics().loadTopic(topic.getId()));
    }
}
