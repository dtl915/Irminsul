package use_case.add_child_node;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import use_case.exceptions.RepositoryException;

import entity.ConceptNode;
import entity.Edge;
import entity.Message;
import entity.Topic;

import java.time.Instant;


class AddChildNodeInteractorTest {

    /** The conversation repository the use case uses. */
    private InMemoryConversationRepository conversations;
    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private AddChildNodeInteractor interactor;

    /** The topic used in the test. */
    private Topic topic;
    /** The topic's root. */
    private ConceptNode root;
    /** The root's child. */
    private ConceptNode child;

    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        repository = new InMemoryTopicRepository(conversations);
        presenter = new FakePresenter();
        interactor = new AddChildNodeInteractor(repository, presenter);

        // A saved topic: Recursion -> Base case
        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        repository.save(topic);          // also makes it the current topic
    }

    private Topic stored() {
        return repository.loadTopic(topic.getId());
    }

    private String newNodeId() {
        return presenter.success.newNode().nodeId();
    }


    // ---------- success ----------

    @Test
    void addsChildUnderParentAndSavesIt() {
        interactor.execute(new AddChildNodeInputData(root.getId(), "Tail recursion"));

        Topic stored = stored();
        assertEquals(3, stored.getNodes().size());
        ConceptNode added = stored.getNode(newNodeId());
        assertEquals("Tail recursion", added.getTitle());
        assertTrue(stored.getEdges().contains(new Edge(root.getId(), newNodeId())));
        assertNull(presenter.failMessage);
    }

    @Test
    void newChildStartsUnvisitedAndNotExpanded() {
        interactor.execute(new AddChildNodeInputData(root.getId(), "Tail recursion"));

        ConceptNode added = stored().getNode(newNodeId());
        assertEquals("UNVISITED", added.getState().name());
        assertFalse(added.isExpanded());
    }

    @Test
    void outputHasNewNodeAndEdgeFromParentToIt() {
        interactor.execute(new AddChildNodeInputData(root.getId(), "Tail recursion"));

        assertEquals("Tail recursion", presenter.success.newNode().title());
        assertEquals(root.getId(), presenter.success.newEdge().fromNodeId());
        assertEquals(newNodeId(), presenter.success.newEdge().toNodeId());
    }

    @Test
    void canAddChildToANonRootNode() {
        interactor.execute(new AddChildNodeInputData(child.getId(), "Factorial example"));

        assertTrue(stored().getEdges().contains(new Edge(child.getId(), newNodeId())));
    }

    @Test
    void sameTitleTwiceCreatesTwoSeparateNodes() {
        interactor.execute(new AddChildNodeInputData(root.getId(), "Example"));
        String firstId = newNodeId();
        interactor.execute(new AddChildNodeInputData(root.getId(), "Example"));
        String secondId = newNodeId();

        assertNotEquals(firstId, secondId);
        assertEquals(4, stored().getNodes().size());
    }

    @Test
    void newChildCanReceiveMessages() {
        interactor.execute(new AddChildNodeInputData(root.getId(), "Tail recursion"));

        assertDoesNotThrow(() -> conversations.appendMessage(newNodeId(),
                new Message(Message.Role.USER, "What is this?", Instant.ofEpochMilli(1))));
    }

    // ---------- invalid input ----------

    @Test
    void blankTitleShowsErrorAndAddsNothing() {
        interactor.execute(new AddChildNodeInputData(root.getId(), "   "));

        assertEquals("Title can't be empty", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(2, stored().getNodes().size());
    }

    @Test
    void nullTitleShowsErrorAndAddsNothing() {
        interactor.execute(new AddChildNodeInputData(root.getId(), null));

        assertEquals("Title can't be empty", presenter.failMessage);
        assertEquals(2, stored().getNodes().size());
    }

    @Test
    void unknownParentShowsErrorAndAddsNothing() {
        interactor.execute(new AddChildNodeInputData("no-such-node", "Tail recursion"));

        assertEquals("Concept not found", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(2, stored().getNodes().size());
    }

    // ---------- failures outside the interactor ----------

    @Test
    void noOpenTopicShowsError() {
        InMemoryTopicRepository empty = new InMemoryTopicRepository(new InMemoryConversationRepository());
        AddChildNodeInteractor noTopic = new AddChildNodeInteractor(empty, presenter);

        noTopic.execute(new AddChildNodeInputData(root.getId(), "Tail recursion"));

        assertEquals("No topic is open", presenter.failMessage);
        assertNull(presenter.success);
    }

    @Test
    void saveFailureShowsErrorAndStoresNothing() {
        FailingSaveRepository failing = new FailingSaveRepository();
        failing.save(topic);
        failing.failNext = true;
        AddChildNodeInteractor withFailingSave = new AddChildNodeInteractor(failing, presenter);

        withFailingSave.execute(new AddChildNodeInputData(root.getId(), "Tail recursion"));

        assertEquals("Failed to save the new node", presenter.failMessage);
        assertEquals(2, failing.getCurrentTopic().getNodes().size());
        assertNull(presenter.success);
        assertEquals(2, failing.loadTopic(topic.getId()).getNodes().size());
    }

    // ---------- fakes ----------

    private static final class FakePresenter implements AddChildNodeOutputBoundary {
        /** The success output reported, or null. */
        private AddChildNodeOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(AddChildNodeOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            failMessage = message;
        }
    }

    private static final class FailingSaveRepository extends InMemoryTopicRepository {
        /** Whether the next save throws. */
        private boolean failNext;

        FailingSaveRepository() {
            super(new InMemoryConversationRepository());
        }

        @Override
        public void save(Topic topic) {
            if (failNext) {
                throw new RepositoryException("disk full", null);
            }
            super.save(topic);
        }
    }
}
