package use_case.regenerate_overview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConceptContext;
import use_case.gateway.FakeLLMGateway;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.ChildTitlesContextBuilder;

/** Tests UC-4's interactor against a fake repository, LLM and presenter. */
class RegenerateOverviewInteractorTest {

    private static final String OLD = "A set with an operation.";

    private FakeRepo repo;
    private FakeLLMGateway llm;
    private FakePresenter presenter;
    private RegenerateOverviewInteractor interactor;

    @BeforeEach
    void setUp() {
        // pre -> n -> c1, n -> c2 ; n is expanded with an overview
        ConceptNode pre = new ConceptNode("pre", "Sets", "", ConceptNode.States.UNVISITED, false);
        ConceptNode n = new ConceptNode("n", "Groups", OLD, ConceptNode.States.VISITED, true);
        ConceptNode c1 = new ConceptNode("c1", "Subgroups", "", ConceptNode.States.UNVISITED, false);
        ConceptNode c2 = new ConceptNode("c2", "Cosets", "", ConceptNode.States.UNVISITED, false);
        Topic topic = new Topic("t1", "Groups", "n", List.of(pre, n, c1, c2),
                List.of(new Edge("pre", "n"), new Edge("n", "c1"), new Edge("n", "c2")));

        repo = new FakeRepo(topic);
        llm = new FakeLLMGateway();
        presenter = new FakePresenter();
        interactor = new RegenerateOverviewInteractor(repo, llm, new ChildTitlesContextBuilder(), presenter);
    }

    @Test
    void replacesOverviewSavesAndPresents() {
        llm.overview = "Groups are sets closed under an associative operation.";

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals("Groups are sets closed under an associative operation.",
                repo.topic.getNode("n").getOverview());
        assertEquals(1, repo.saves);
        assertEquals(new RegenerateOverviewOutputData("n",
                "Groups are sets closed under an associative operation."), presenter.success);
        assertEquals(List.of("success"), presenter.calls);
    }

    @Test
    void sendsTitleAndOnlyChildTitlesAsContext() {
        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals(List.of("regenerate"), llm.calls);
        assertEquals(new ConceptContext("Groups", "", List.of("Subgroups", "Cosets")), llm.contexts.get(0));
    }

    @Test
    void leavesNeighboursAndEdgesUnchanged() {
        List<Edge> edgesBefore = repo.topic.getEdges();

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals(edgesBefore, repo.topic.getEdges());
        assertEquals(4, repo.topic.getNodes().size());
        assertEquals(ConceptNode.States.VISITED, repo.topic.getNode("n").getState());
    }

    @Test
    void keepsOldOverviewWhenServiceFails() {
        llm.failWithLlmError();

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals(OLD, repo.topic.getNode("n").getOverview());
        assertEquals(0, repo.saves);
        assertEquals(RegenerateOverviewInteractor.LLM_FAILED_MESSAGE, presenter.failMessage);
        assertNull(presenter.success);
    }

    @Test
    void keepsOldOverviewWhenServiceReturnsBlank() {
        llm.overview = "   ";

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals(OLD, repo.topic.getNode("n").getOverview());
        assertEquals(0, repo.saves);
        assertEquals(List.of("fail"), presenter.calls);
    }

    @Test
    void asksForSettingsWhenNoneConfigured() {
        llm.failWithMissingSettings();

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals(List.of("missingSettings"), presenter.calls);
        assertEquals(OLD, repo.topic.getNode("n").getOverview());
    }

    @Test
    void keepsNewOverviewInMemoryAndAlertsWhenSaveFails() {
        llm.overview = "New overview.";
        repo.saveFailure = new RepositoryException("disk full");

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals("New overview.", repo.topic.getNode("n").getOverview());
        assertEquals(List.of("success", "fail"), presenter.calls);
        assertEquals(new RegenerateOverviewOutputData("n", "New overview."), presenter.success);
        assertEquals(RegenerateOverviewInteractor.SAVE_FAILED_MESSAGE, presenter.failMessage);
    }

    @Test
    void rejectsUnexpandedNodeWithoutCallingService() {
        interactor.execute(new RegenerateOverviewInputData("c1"));

        assertEquals(RegenerateOverviewInteractor.NOT_EXPANDED_MESSAGE, presenter.failMessage);
        assertEquals(List.of(), llm.calls);
    }

    @Test
    void rejectsUnknownNodeWithoutCallingService() {
        interactor.execute(new RegenerateOverviewInputData("nope"));

        assertEquals(RegenerateOverviewInteractor.NODE_NOT_FOUND_MESSAGE, presenter.failMessage);
        assertEquals(List.of(), llm.calls);
    }

    @Test
    void failsWhenNoTopicIsOpen() {
        repo.noTopicOpen = true;

        interactor.execute(new RegenerateOverviewInputData("n"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals(RegenerateOverviewInteractor.NO_TOPIC_MESSAGE, presenter.failMessage);
        assertEquals(List.of(), llm.calls);
    }

    private static final class FakeRepo implements TopicRepository {
        private final Topic topic;
        private int saves;
        private RepositoryException saveFailure;
        private boolean noTopicOpen;

        FakeRepo(Topic topic) {
            this.topic = topic;
        }

        @Override
        public Topic getCurrentTopic() {
            if (noTopicOpen) {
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

    private static final class FakePresenter implements RegenerateOverviewOutputBoundary {
        private final List<String> calls = new ArrayList<>();
        private RegenerateOverviewOutputData success;
        private String failMessage;

        @Override
        public void prepareSuccessView(RegenerateOverviewOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }

        @Override
        public void prepareMissingSettingsView() {
            calls.add("missingSettings");
        }
    }
}
