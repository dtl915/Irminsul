package use_case.toggle_mastery;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.ConceptNode.States;
import entity.Topic;
import use_case.exceptions.RepositoryException;

/** Tests for {@link ToggleMasteryInteractor}. */
class ToggleMasteryInteractorTest {

    private InMemoryTopicRepository repository;
    private FakePresenter presenter;
    private ToggleMasteryInteractor interactor;

    private Topic topic;
    private ConceptNode root;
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

    /** The child's state as stored in the repository, not in memory. */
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
        ToggleMasteryOutputData success;
        String failMessage;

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
        boolean failNext;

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
