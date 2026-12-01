package use_case.delete_node;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Edge;
import entity.Message;
import entity.Topic;
import use_case.exceptions.RepositoryException;

import java.time.Instant;
import java.util.*;
;

class DeleteNodeInteractorTest {

    private InMemoryConversationRepository conversations;
    private InMemoryTopicRepository repository;
    private FakePresenter presenter;
    private DeleteNodeInteractor interactor;

    // Sample graph:  P -> R -> C -> D   (P is the root's prerequisite)
    private Topic topic;
    private ConceptNode prereq, root, child, grandchild;

    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        repository = new InMemoryTopicRepository(conversations);
        presenter = new FakePresenter();
        interactor = new DeleteNodeInteractor(repository, presenter);

        root = new ConceptNode("Recursion");
        prereq = new ConceptNode("Functions");
        child = new ConceptNode("Base case");
        grandchild = new ConceptNode("Stopping condition");
        topic = new Topic("Recursion", root);
        topic.addPrereq(root.getId(), prereq);
        topic.addChild(root.getId(), child);
        topic.addChild(child.getId(), grandchild);
        repository.save(topic);          // also makes it the current topic
    }

    private static Set<String> nodeIds(Topic t) {
        Set<String> ids = new HashSet<>();
        for (ConceptNode n : t.getNodes()) {
            ids.add(n.getId());
        }
        return ids;
    }

    private Set<String> storedIds() {
        return nodeIds(repository.loadTopic(topic.getId()));
    }

    private Set<String> liveIds() {
        return nodeIds(repository.getCurrentTopic());
    }

    private Set<String> all() {
        return Set.of(prereq.getId(), root.getId(), child.getId(), grandchild.getId());
    }

    // ---------- first round: confirmation ----------

    @Test
    void requestListsNodeAndEverythingItDisconnects() {
        interactor.execute(new DeleteNodeInputData(child.getId(), false));

        assertEquals(child.getId(), presenter.confirmationTargetId);
        Set<String> listed = new HashSet<>();
        for (DeleteConfirmationData d : presenter.confirmationData) {
            listed.add(d.nodeId());                                   
        }
        assertEquals(Set.of(child.getId(), grandchild.getId()), listed);
    }

    @Test
    void requestChangesNothing() {
        interactor.execute(new DeleteNodeInputData(child.getId(), false));

        assertEquals(all(), storedIds());
        assertEquals(all(), liveIds());
        assertNull(presenter.success);
        assertNull(presenter.failMessage);
    }

    // ---------- second round: confirmed delete ----------

    @Test
    void confirmedDeleteRemovesNodeAndItsSubtreeEverywhere() {
        interactor.execute(new DeleteNodeInputData(child.getId(), true));

        Set<String> remaining = Set.of(prereq.getId(), root.getId());
        assertEquals(remaining, storedIds());
        assertEquals(remaining, liveIds());
        assertEquals(Set.of(child.getId(), grandchild.getId()),
                new HashSet<>(presenter.success.removedNodeIds()));      // CHECK accessor name
        assertNull(presenter.failMessage);
    }

    @Test
    void confirmedDeleteRemovesTheirEdges() {
        interactor.execute(new DeleteNodeInputData(child.getId(), true));

        for (Edge e : repository.loadTopic(topic.getId()).getEdges()) {
            assertNotEquals(child.getId(), e.fromNodeId());
            assertNotEquals(child.getId(), e.toNodeId());
        }
    }

    @Test
    void deletingALeafRemovesOnlyIt() {
        interactor.execute(new DeleteNodeInputData(grandchild.getId(), true));

        assertEquals(Set.of(prereq.getId(), root.getId(), child.getId()), storedIds());
    }

    @Test
    void deletingTheRootsPrerequisiteKeepsTheRest() {
        interactor.execute(new DeleteNodeInputData(prereq.getId(), true));

        assertEquals(Set.of(root.getId(), child.getId(), grandchild.getId()), storedIds());
    }

    @Test
    void nodeWithAnotherPathToTheRootSurvives() {
        // R -> C -> D and R -> X -> D: D has two parents
        ConceptNode r = new ConceptNode("Root");
        ConceptNode c = new ConceptNode("C");
        ConceptNode x = new ConceptNode("X");
        ConceptNode d = new ConceptNode("D");
        Topic diamond = new Topic("diamond", "Diamond", r.getId(), List.of(r, c, x, d), List.of(
                new Edge(r.getId(), c.getId()), new Edge(r.getId(), x.getId()),
                new Edge(c.getId(), d.getId()), new Edge(x.getId(), d.getId())));
        repository.save(diamond);

        interactor.execute(new DeleteNodeInputData(c.getId(), true));

        assertEquals(Set.of(r.getId(), x.getId(), d.getId()),
                nodeIds(repository.loadTopic("diamond")));
    }

    @Test
    void confirmedDeleteRemovesConversationsOfRemovedNodesOnly() {
        conversations.appendMessage(child.getId(), new Message(Message.Role.USER, "bye", Instant.ofEpochMilli(1)));
        conversations.appendMessage(root.getId(), new Message(Message.Role.USER, "keep", Instant.ofEpochMilli(2)));

        interactor.execute(new DeleteNodeInputData(child.getId(), true));

        assertTrue(conversations.loadConversation(child.getId()).isEmpty());
        assertEquals(1, conversations.loadConversation(root.getId()).getMessages().size());
    }


    // ---------- rejected in both rounds ----------

    @Test
    void rootCannotBeDeletedInEitherRound() {
        interactor.execute(new DeleteNodeInputData(root.getId(), false));
        assertEquals("The root concept can't be deleted", presenter.failMessage);
        assertNull(presenter.confirmationData);

        presenter.failMessage = null;
        interactor.execute(new DeleteNodeInputData(root.getId(), true));
        assertEquals("The root concept can't be deleted", presenter.failMessage);
        assertEquals(all(), storedIds());
    }

    @Test
    void unknownNodeFailsInEitherRound() {
        interactor.execute(new DeleteNodeInputData("no-such-node", false));
        assertEquals("Concept not found", presenter.failMessage);

        presenter.failMessage = null;
        interactor.execute(new DeleteNodeInputData("no-such-node", true));
        assertEquals("Concept not found", presenter.failMessage);
        assertEquals(all(), storedIds());
    }

    @Test
    void noOpenTopicShowsError() {
        InMemoryTopicRepository empty = new InMemoryTopicRepository(new InMemoryConversationRepository());

        new DeleteNodeInteractor(empty, presenter).execute(new DeleteNodeInputData(child.getId(), true));

        assertEquals("No topic is open", presenter.failMessage);
        assertNull(presenter.success);
    }

    @Test
    void deleteFailureShowsErrorAndChangesNothing() {
        FailingDeleteRepository failing = new FailingDeleteRepository();
        failing.save(topic);

        new DeleteNodeInteractor(failing, presenter).execute(new DeleteNodeInputData(child.getId(), true));

        assertEquals("Couldn't delete the concept", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(all(), nodeIds(failing.loadTopic(topic.getId())));   // storage unchanged
        assertEquals(all(), nodeIds(failing.getCurrentTopic()));          // live topic unchanged
    }


    // ---------- fakes ----------

    private static final class FakePresenter implements DeleteNodeOutputBoundary {
        String confirmationTargetId;
        List<DeleteConfirmationData> confirmationData;
        DeleteNodeOutputData success;
        String failMessage;

        @Override
        public void prepareConfirmationView(String targetId, List<DeleteConfirmationData> data) {   // CHECK signature
            confirmationTargetId = targetId;
            confirmationData = data;
        }

        @Override
        public void prepareSuccessView(DeleteNodeOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            failMessage = message;
        }
    }

    private static final class FailingDeleteRepository extends InMemoryTopicRepository {
        FailingDeleteRepository() {
            super(new InMemoryConversationRepository());
        }

        @Override
        public void deleteNodes(Set<String> nodeIds) {
            throw new RepositoryException("disk full", null);
        }
    }
}