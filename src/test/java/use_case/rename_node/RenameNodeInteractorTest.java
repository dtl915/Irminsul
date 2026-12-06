package use_case.rename_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;

class RenameNodeInteractorTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private RenameNodeInteractor interactor;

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
        interactor = new RenameNodeInteractor(repository, presenter);

        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        repository.save(topic); // also makes it the current topic
    }

    // The child's title as stored in the repository, not in memory.
    private String storedChildTitle() {
        return repository.loadTopic(topic.getId()).getNode(child.getId()).getTitle();
    }

    // ---------- success ----------

    @Test
    void renamesNodeAndSavesIt() {
        interactor.execute(new RenameNodeInputData(child.getId(), "Stopping condition"));

        assertEquals("Stopping condition", storedChildTitle());
        assertNotNull(presenter.success);
        assertEquals(child.getId(), presenter.success.node().nodeId());
        assertEquals("Stopping condition", presenter.success.node().title());
        assertNull(presenter.failMessage);
    }

    @Test
    void renamingOneNodeLeavesOthersUnchanged() {
        interactor.execute(new RenameNodeInputData(child.getId(), "Stopping condition"));

        Topic stored = repository.loadTopic(topic.getId());
        assertEquals("Recursion", stored.getNode(root.getId()).getTitle());
    }

    // ---------- invalid input ----------

    @Test
    void blankTitleShowsErrorAndChangesNothing() {
        interactor.execute(new RenameNodeInputData(child.getId(), "   "));

        assertEquals("Title can't be empty.", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals("Base case", storedChildTitle());
    }

    @Test
    void nullTitleShowsErrorAndChangesNothing() {
        interactor.execute(new RenameNodeInputData(child.getId(), null));

        assertEquals("Title can't be empty.", presenter.failMessage);
        assertEquals("Base case", storedChildTitle());
    }

    @Test
    void unknownNodeShowsErrorAndChangesNothing() {
        interactor.execute(new RenameNodeInputData("no-such-node", "New title"));

        assertEquals("Concept not found.", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals("Base case", storedChildTitle());
    }

    // ---------- failures outside the interactor ----------

    @Test
    void noOpenTopicShowsError() {
        InMemoryTopicRepository empty = new InMemoryTopicRepository(new InMemoryConversationRepository());
        RenameNodeInteractor noTopic = new RenameNodeInteractor(empty, presenter);

        noTopic.execute(new RenameNodeInputData(child.getId(), "New title"));

        assertEquals("No topic is open.", presenter.failMessage);
        assertNull(presenter.success);
    }

    @Test
    void saveFailureShowsErrorAndKeepsStoredTitle() {
        FailingSaveRepository failing = new FailingSaveRepository();
        failing.save(topic); // set-up save succeeds
        failing.failNext = true; // the interactor's save will fail
        RenameNodeInteractor withFailingSave = new RenameNodeInteractor(failing, presenter);

        withFailingSave.execute(new RenameNodeInputData(child.getId(), "Stopping condition"));

        assertEquals("Failed to save the new title.", presenter.failMessage);
        assertEquals("Base case", failing.getCurrentTopic().getNode(child.getId()).getTitle());
        assertNull(presenter.success);
        assertEquals("Base case",
                failing.loadTopic(topic.getId()).getNode(child.getId()).getTitle());
    }

    // ---------- fakes ----------

    /** Records what the interactor reported. */
    private static final class FakePresenter implements RenameNodeOutputBoundary {
        /** The success output reported, or null. */
        private RenameNodeOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(RenameNodeOutputData outputData) {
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
