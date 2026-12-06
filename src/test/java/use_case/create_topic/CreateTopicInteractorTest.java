package use_case.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link CreateTopicInteractor}, use case UC-1. */
class CreateTopicInteractorTest {

    /** The root's overview in the LLM's answer. */
    private static final String OVERVIEW = "A group is a set with an associative operation.";

    /** The topic repository the use case uses. */
    private FakeRepo repo;
    /** Stands in for the LLM. */
    private FakeLLMGateway llm;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private CreateTopicInteractor interactor;

    /** Creates the interactor with an empty repository and an LLM with no canned answers yet. */
    @BeforeEach
    void setUp() {
        repo = new FakeRepo();
        llm = new FakeLLMGateway();
        presenter = new FakePresenter();
        interactor = new CreateTopicInteractor(repo, llm, presenter);
    }

    /**
     * Queues the LLM's next expansion, with {@link #OVERVIEW} as its overview.
     *
     * @param prereqs  titles of the prerequisites
     * @param children titles of the children
     */
    private void answerWith(List<String> prereqs, List<String> children) {
        answerWith(OVERVIEW, prereqs, children);
    }

    /**
     * Queues the LLM's next expansion.
     *
     * @param overview the overview
     * @param prereqs  titles of the prerequisites
     * @param children titles of the children
     */
    private void answerWith(String overview, List<String> prereqs, List<String> children) {
        ExpansionResult result = new ExpansionResult(overview, prereqs, children);
        llm.expansions().add(result);
    }

    /**
     * Finds the root node of the presented topic.
     *
     * @return the root node's DTO
     */
    private NodeDto presentedRoot() {
        TopicDto topic = presenter.success.topic();
        return findNode(topic, topic.rootNodeId());
    }

    /**
     * Finds a node of a topic DTO by id.
     *
     * @param topic  the topic
     * @param nodeId the id to look for
     * @return the node
     */
    private static NodeDto findNode(TopicDto topic, String nodeId) {
        for (NodeDto node : topic.nodes()) {
            if (node.nodeId().equals(nodeId)) {
                return node;
            }
        }
        throw new AssertionError("no node " + nodeId);
    }

    /**
     * Collects the titles of the nodes at the other end of the root's edges.
     *
     * @param topic       the topic
     * @param rootIsStart true for the root's children, false for its prerequisites
     * @return the titles, in edge order
     */
    private static List<String> neighbourTitles(TopicDto topic, boolean rootIsStart) {
        String rootId = topic.rootNodeId();
        List<String> result = new ArrayList<>();
        for (EdgeDto edge : topic.edges()) {
            String start = edge.fromNodeId();
            String end = edge.toNodeId();
            if (rootIsStart && start.equals(rootId)) {
                result.add(findNode(topic, end).title());
            }
            if (!rootIsStart && end.equals(rootId)) {
                result.add(findNode(topic, start).title());
            }
        }
        return result;
    }

    /** The topic and its root are named after the title, and the LLM is asked once to expand the root. */
    @Test
    void asksTheLlmOnceToExpandTheRoot() {
        answerWith(List.of(), List.of());

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("expand"), llm.calls());
        String rootId = repo.saved.getRootNodeId();
        assertEquals(List.of(rootId), llm.expandedNodeIds());
        assertEquals("Groups", repo.saved.getName());
        assertEquals("Groups", presentedRoot().title());
    }

    /** The overview goes on the root; prerequisites become its parents and sub-concepts its children. */
    @Test
    void addsOverviewPrereqsAndChildrenToRoot() {
        answerWith(List.of("Sets", "Functions"), List.of("Subgroups", "Cosets", "Rings"));

        interactor.execute(new CreateTopicInputData("Groups"));

        TopicDto topic = presenter.success.topic();
        assertEquals(OVERVIEW, presentedRoot().overview());
        assertEquals(List.of("Sets", "Functions"), neighbourTitles(topic, false));
        assertEquals(List.of("Subgroups", "Cosets", "Rings"), neighbourTitles(topic, true));
        assertEquals(6, topic.nodes().size());
        assertEquals(5, topic.edges().size());
    }

    /** The root is visited and expanded; the new neighbours are unvisited, unexpanded and have no overview. */
    @Test
    void marksRootVisitedAndExpandedButNotItsNeighbours() {
        answerWith(List.of("Sets"), List.of("Subgroups"));

        interactor.execute(new CreateTopicInputData("Groups"));

        TopicDto topic = presenter.success.topic();
        for (NodeDto node : topic.nodes()) {
            boolean isRoot = node.nodeId().equals(topic.rootNodeId());
            String expectedState = isRoot ? "VISITED" : "UNVISITED";
            assertEquals(expectedState, node.state(), node.title());
            assertEquals(isRoot, node.expanded(), node.title());
        }
        String prereqId = topic.edges().get(0).fromNodeId();
        assertEquals("", findNode(topic, prereqId).overview());
    }

    /** The topic is saved once, and the saved topic is the one presented. */
    @Test
    void savesTheNewTopicOnceAndPresentsIt() {
        answerWith(List.of("Sets"), List.of("Subgroups"));

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(1, repo.saves);
        assertEquals(TopicDto.from(repo.saved), presenter.success.topic());
        assertEquals(List.of("success"), presenter.calls);
    }

    /** Spaces around the title are removed. */
    @Test
    void stripsTheTitle() {
        answerWith(List.of(), List.of());

        interactor.execute(new CreateTopicInputData("  Groups \n"));

        assertEquals("Groups", repo.saved.getName());
        assertEquals("Groups", presentedRoot().title());
    }

    /** A blank title is rejected before the LLM is called; nothing is saved (2a). */
    @Test
    void rejectsBlankTitle() {
        interactor.execute(new CreateTopicInputData("   "));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Title cannot be empty", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
        assertEquals(0, repo.saves);
    }

    /** A null title is treated like a blank one. */
    @Test
    void rejectsNullTitle() {
        interactor.execute(new CreateTopicInputData(null));

        assertEquals("Title cannot be empty", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
    }

    /** With no prerequisites and no children, the root is still expanded and has its overview (4b). */
    @Test
    void zeroNeighboursGivesAnExpandedRootWithOnlyAnOverview() {
        answerWith(List.of(), List.of());

        interactor.execute(new CreateTopicInputData("Groups"));

        TopicDto topic = presenter.success.topic();
        assertEquals(1, topic.nodes().size());
        assertTrue(topic.edges().isEmpty());
        assertTrue(presentedRoot().expanded());
        assertEquals(OVERVIEW, presentedRoot().overview());
        assertEquals(1, repo.saves);
    }

    /** If the LLM fails, an error is shown and nothing is created or saved (4c). */
    @Test
    void createsNothingWhenServiceFails() {
        llm.failWithLlmError();

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Couldn't reach the AI service", presenter.failMessage);
        assertEquals(0, repo.saves);
        assertNull(presenter.success);
    }

    /** Without an LLM provider the settings screen is requested, and nothing is created. */
    @Test
    void asksForSettingsWhenNoProviderIsSet() {
        llm.failWithMissingSettings();

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("missingSettings"), presenter.calls);
        assertEquals(0, repo.saves);
    }

    /** If the save fails, only the save error is shown; the topic is never shown (UC-12). */
    @Test
    void showsOnlySaveErrorWhenSaveFails() {
        answerWith(List.of("Sets"), List.of("Subgroups"));
        repo.saveFailure = new RepositoryException("disk full");

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Couldn't save your changes", presenter.failMessage);
    }

    /** Repository that records saves and can be made to fail. */
    private static final class FakeRepo implements TopicRepository {
        /** The topic last saved. */
        private Topic saved;
        /** How many times the topic was saved. */
        private int saves;
        /** Thrown when saving, if set. */
        private RepositoryException saveFailure;

        @Override
        public void save(Topic topic) {
            if (saveFailure != null) {
                throw saveFailure;
            }
            saves++;
            saved = topic;
        }

        @Override
        public Topic getCurrentTopic() {
            throw new UnsupportedOperationException();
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
    private static final class FakePresenter implements CreateTopicOutputBoundary {
        /** The calls made to the fakes, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The success output reported, or null. */
        private CreateTopicOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(CreateTopicOutputData outputData) {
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
