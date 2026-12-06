package use_case.open_node;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.NodeDto;

/** Tests for {@link OpenNodeInteractor}, use case UC-3. */
class OpenNodeInteractorTest {

    /** The topic repository the use case uses. */
    private FakeRepo repo;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private OpenNodeInteractor interactor;

    /** Builds a topic where n has prerequisite pre and children c1, c2 and leaf; n is expanded but unvisited. */
    @BeforeEach
    void setUp() {
        // pre -> n -> c1, n -> c2 ; n is expanded but not visited yet
        ConceptNode pre = new ConceptNode("pre", "Sets", "", ConceptNode.States.UNVISITED, false);
        ConceptNode n = new ConceptNode("n", "Groups", "A set with an operation.",
                ConceptNode.States.UNVISITED, true);
        ConceptNode c1 = new ConceptNode("c1", "Subgroups", "", ConceptNode.States.UNVISITED, false);
        ConceptNode c2 = new ConceptNode("c2", "Cosets", "", ConceptNode.States.UNVISITED, false);
        ConceptNode leaf = new ConceptNode("leaf", "Rings", "", ConceptNode.States.UNVISITED, false);
        Topic topic = new Topic("t1", "Groups", "n", List.of(pre, n, c1, c2, leaf),
                List.of(new Edge("pre", "n"), new Edge("n", "c1"), new Edge("n", "c2"), new Edge("n", "leaf")));

        repo = new FakeRepo(topic);
        presenter = new FakePresenter();
        interactor = new OpenNodeInteractor(repo, presenter);
    }

    /** Opening a node presents it with its prerequisites and children. */
    @Test
    void presentsNodeWithPrereqsAndChildren() {
        interactor.execute(new OpenNodeInputData("n"));

        OpenNodeOutputData out = presenter.success;
        assertEquals(new NodeDto("n", "Groups", "A set with an operation.", "VISITED", true), out.node());
        assertEquals(List.of("pre"), out.prereqs().stream().map(NodeDto::nodeId).toList());
        assertEquals(List.of("c1", "c2", "leaf"), out.children().stream().map(NodeDto::nodeId).toList());
        assertEquals(List.of("success"), presenter.calls);
    }

    /** Opening an unvisited node marks it visited and saves the topic once. */
    @Test
    void marksUnvisitedNodeVisitedAndSaves() {
        interactor.execute(new OpenNodeInputData("n"));

        assertEquals(ConceptNode.States.VISITED, repo.topic.getNode("n").getState());
        assertEquals(1, repo.saves);
    }

    /** Opening a node that is already visited does not save again. */
    @Test
    void doesNotSaveWhenAlreadyVisited() {
        repo.topic.getNode("n").markVisited();

        interactor.execute(new OpenNodeInputData("n"));

        assertEquals(0, repo.saves);
        assertEquals("VISITED", presenter.success.node().state());
    }

    /** Opening a mastered node keeps it mastered and does not save. */
    @Test
    void keepsMasteredStateWhenOpened() {
        repo.topic.getNode("n").markMastered();

        interactor.execute(new OpenNodeInputData("n"));

        assertEquals("MASTERED", presenter.success.node().state());
        assertEquals(0, repo.saves);
    }

    /** Only the opened node is marked visited, not its neighbours. */
    @Test
    void neighboursAreNotMarkedVisited() {
        interactor.execute(new OpenNodeInputData("n"));

        assertEquals(ConceptNode.States.UNVISITED, repo.topic.getNode("c1").getState());
        assertEquals(ConceptNode.States.UNVISITED, repo.topic.getNode("pre").getState());
    }

    /** An id that is not in the topic fails with "Concept not found". */
    @Test
    void failsForUnknownNode() {
        interactor.execute(new OpenNodeInputData("nope"));

        assertEquals("Concept not found", presenter.failMessage);
        assertEquals(List.of("fail"), presenter.calls);
    }

    /** A failed save still opens the node, then shows the save error on top. */
    @Test
    void opensNodeAndWarnsWhenSaveFails() {
        repo.saveFailure = new RepositoryException("disk full");

        interactor.execute(new OpenNodeInputData("n"));

        assertEquals("VISITED", presenter.success.node().state());
        assertEquals("Couldn't save your changes", presenter.failMessage);
        assertEquals(List.of("success", "fail"), presenter.calls);
    }

    /** After a failed save the node stays visited in memory (UC-12 3a). */
    @Test
    void failedSaveKeepsVisitInMemory() {
        repo.saveFailure = new RepositoryException("disk full");

        interactor.execute(new OpenNodeInputData("n"));

        assertEquals(ConceptNode.States.VISITED, repo.topic.getNode("n").getState());
    }

    /** Opening the node again retries the save that failed. */
    @Test
    void reopeningRetriesFailedSave() {
        repo.saveFailure = new RepositoryException("disk full");
        interactor.execute(new OpenNodeInputData("n"));

        repo.saveFailure = null;
        interactor.execute(new OpenNodeInputData("n"));

        assertEquals(1, repo.saves);
        assertEquals("VISITED", presenter.success.node().state());
        assertEquals(List.of("success", "fail", "success"), presenter.calls);
    }

    /** Once the retried save succeeds, opening the node again does not save. */
    @Test
    void doesNotSaveAgainAfterRetrySucceeded() {
        repo.saveFailure = new RepositoryException("disk full");
        interactor.execute(new OpenNodeInputData("n"));
        repo.saveFailure = null;
        interactor.execute(new OpenNodeInputData("n"));

        interactor.execute(new OpenNodeInputData("n"));

        assertEquals(1, repo.saves);
    }

    /** With no topic open, the interactor fails with "No topic is open" instead of crashing. */
    @Test
    void failsWhenNoTopicIsOpen() {
        repo.topic = null;

        interactor.execute(new OpenNodeInputData("n"));

        assertEquals("No topic is open", presenter.failMessage);
        assertEquals(List.of("fail"), presenter.calls);
    }

    /** Repository holding one topic in memory; it counts saves and can be made to fail them. */
    private static final class FakeRepo implements TopicRepository {
        /** The topic used in the test. */
        private Topic topic;
        /** How many times the topic was saved. */
        private int saves;
        /** Thrown when saving, if set. */
        private RepositoryException saveFailure;

        FakeRepo(Topic topic) {
            this.topic = topic;
        }

        @Override
        public Topic getCurrentTopic() {
            if (topic == null) {
                throw new IllegalStateException("no topic is open");
            }
            return topic;
        }

        @Override
        public void save(Topic t) {
            if (saveFailure != null) {
                throw saveFailure;
            }
            saves++;
        }

        @Override
        public List<TopicSummary> listTopics() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Topic loadTopic(String topicId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteNodes(Set<String> nodeIds) {
            throw new UnsupportedOperationException();
        }
    }

    /** Presenter that records which views were prepared and with what. */
    private static final class FakePresenter implements OpenNodeOutputBoundary {
        /** The calls made to the fakes, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The success output reported, or null. */
        private OpenNodeOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(OpenNodeOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }
    }
}
