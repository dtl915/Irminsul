package use_case.toggle_mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.ConceptNode.States;
import entity.Topic;
import use_case.exceptions.RepositoryException;

/** Tests for {@link ToggleMasteryInteractor}. */
class ToggleMasteryInteractorTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private ToggleMasteryInteractor interactor;

    /** The topic used in the test. */
    private Topic topic;
    /** The topic's root. */
    private ConceptNode root;
    /** The root's child. */
    private ConceptNode child;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTopicRepository(new InMemoryConversationRepository());
        presenter = new FakePresenter();
        interactor = new ToggleMasteryInteractor(repository, presenter);

        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        repository.save(topic);
    }

    /**
     * Reads the child's state as stored in the repository, not in memory.
     *
     * @return the stored state
     */
    private States storedChildState() {
        return repository.loadTopic(topic.getId()).getNode(child.getId()).getState();
    }

    @Test
    void unvisitedNodeBecomesMastered() {
        interactor.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals(States.MASTERED, storedChildState());
        assertEquals(new ToggleMasteryOutputData(child.getId(), "MASTERED"), presenter.success);
        assertNull(presenter.failMessage);
    }

    @Test
    void visitedNodeBecomesMastered() {
        child.markVisited();
        repository.save(topic);

        interactor.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals(States.MASTERED, storedChildState());
        assertEquals("MASTERED", presenter.success.newState());
    }

    @Test
    void masteredNodeBecomesVisited() {
        child.markMastered();
        repository.save(topic);

        interactor.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals(States.VISITED, storedChildState());
        assertEquals(new ToggleMasteryOutputData(child.getId(), "VISITED"), presenter.success);
        assertNull(presenter.failMessage);
    }

    @Test
    void togglingTwiceReturnsToVisited() {
        interactor.execute(new ToggleMasteryInputData(child.getId()));
        interactor.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals(States.VISITED, storedChildState());
    }

    @Test
    void togglingOneNodeLeavesOthersUnchanged() {
        interactor.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals(States.UNVISITED,
                repository.loadTopic(topic.getId()).getNode(root.getId()).getState());
    }

    @Test
    void unknownNodeShowsErrorAndChangesNothing() {
        interactor.execute(new ToggleMasteryInputData("no-such-node"));

        assertEquals("Concept not found", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(States.UNVISITED, storedChildState());
    }

    @Test
    void saveFailureRestoresMasteredState() {
        FailingSaveRepository failing = new FailingSaveRepository();
        failing.save(topic);
        child.markMastered();
        failing.failNext = true;
        ToggleMasteryInteractor withFailingSave = new ToggleMasteryInteractor(failing, presenter);

        withFailingSave.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals("Couldn't set the state", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(States.MASTERED, failing.getCurrentTopic().getNode(child.getId()).getState());
    }

    @Test
    void saveFailureRestoresUnvisitedState() {
        FailingSaveRepository failing = new FailingSaveRepository();
        failing.save(topic);
        failing.failNext = true;
        ToggleMasteryInteractor withFailingSave = new ToggleMasteryInteractor(failing, presenter);

        withFailingSave.execute(new ToggleMasteryInputData(child.getId()));

        assertEquals("Couldn't set the state", presenter.failMessage);
        assertEquals(States.UNVISITED, failing.getCurrentTopic().getNode(child.getId()).getState());
        assertEquals(States.UNVISITED,
                failing.loadTopic(topic.getId()).getNode(child.getId()).getState());
    }

    /** Records what the interactor reported. */
    private static final class FakePresenter implements ToggleMasteryOutputBoundary {
        /** The success output reported, or null. */
        private ToggleMasteryOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(ToggleMasteryOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            failMessage = message;
        }
    }

    /** An in-memory repository whose save can be made to fail. */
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
