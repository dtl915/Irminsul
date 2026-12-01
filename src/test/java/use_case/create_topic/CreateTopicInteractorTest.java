package use_case.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link CreateTopicInteractor}, use case UC-1. */
class CreateTopicInteractorTest {

    private static final String OVERVIEW = "A group is a set with an associative operation.";

    private FakeRepo repo;
    private FakeLLMGateway llm;
    private FakePresenter presenter;
    private CreateTopicInteractor interactor;

    /** Creates the interactor with an empty repository and an LLM with no canned answers yet. */
    @BeforeEach
    void setUp() {
        repo = new FakeRepo();
        llm = new FakeLLMGateway();
        presenter = new FakePresenter();
        interactor = new CreateTopicInteractor(repo, llm, new ChildTitlesContextBuilder(), presenter);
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
        llm.expansions.add(result);
    }

    /**
     * Collects the titles of the presented root's children.
     *
     * @return the titles, in edge order
     */
    private List<String> presentedChildTitles() {
        TopicDto topic = presenter.success.topic();
        return neighbourTitles(topic, true);
    }

    /**
     * Collects the titles of the presented root's prerequisites.
     *
     * @return the titles, in edge order
     */
    private List<String> presentedPrereqTitles() {
        TopicDto topic = presenter.success.topic();
        return neighbourTitles(topic, false);
    }

    /**
     * Makes a list of numbered titles.
     *
     * @param prefix the start of each title
     * @param count  how many titles
     * @return the titles prefix 1, prefix 2, ...
     */
    private static List<String> titles(String prefix, int count) {
        List<String> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            result.add(prefix + " " + i);
        }
        return result;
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

    /** The topic and its root are named after the title, which is the only context sent to the LLM. */
    @Test
    void sendsOnlyTheTitleAsContext() {
        answerWith(List.of(), List.of());

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("expand"), llm.calls);
        ConceptContext expected = new ConceptContext("Groups", "", List.of());
        assertEquals(List.of(expected), llm.contexts);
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
        assertTrue(llm.calls.isEmpty());
        assertEquals(0, repo.saves);
    }

    /** A null title is treated like a blank one. */
    @Test
    void rejectsNullTitle() {
        interactor.execute(new CreateTopicInputData(null));

        assertEquals("Title cannot be empty", presenter.failMessage);
        assertTrue(llm.calls.isEmpty());
    }

    /** More than 5 children makes the interactor ask once more, and the revised result is used (4a). */
    @Test
    void asksOnceMoreWhenTooManyChildren() {
        answerWith(List.of("Sets"), titles("Child", 7));
        answerWith(List.of("Sets"), titles("Child", 4));

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("expand", "reExpand"), llm.calls);
        assertEquals(titles("Child", 4), presentedChildTitles());
    }

    /** More than 5 prerequisites also makes the interactor ask once more (4a). */
    @Test
    void asksOnceMoreWhenTooManyPrereqs() {
        answerWith(titles("Prereq", 6), List.of());
        answerWith(titles("Prereq", 3), List.of());

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("expand", "reExpand"), llm.calls);
        assertEquals(titles("Prereq", 3), presentedPrereqTitles());
    }

    /** If the revised result is still too long, it is accepted as is and the LLM isn't asked a third time (4a). */
    @Test
    void acceptsRevisedResultEvenIfStillTooLong() {
        answerWith(List.of(), titles("Child", 8));
        answerWith(List.of(), titles("Child", 6));

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("expand", "reExpand"), llm.calls);
        assertEquals(titles("Child", 6), presentedChildTitles());
    }

    /** Exactly 5 of each is within the limit, so the LLM isn't asked again. */
    @Test
    void doesNotAskAgainForExactlyFive() {
        answerWith(titles("Prereq", 5), titles("Child", 5));

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("expand"), llm.calls);
        assertEquals(11, presenter.success.topic().nodes().size());
    }

    /** If asking again fails, the first result is used rather than creating nothing. */
    @Test
    void usesFirstResultWhenAskingAgainFails() {
        answerWith(List.of(), titles("Child", 6));
        answerWith("  ", List.of(), List.of());

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(titles("Child", 6), presentedChildTitles());
        assertEquals(1, repo.saves);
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

    /** Missing prerequisite or child lists are treated as empty. */
    @Test
    void treatsMissingListsAsEmpty() {
        answerWith(OVERVIEW, null, null);

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(1, presenter.success.topic().nodes().size());
    }

    /** Blank titles from the LLM are skipped, and the others are stripped. */
    @Test
    void skipsBlankTitlesFromTheLlm() {
        List<String> children = new ArrayList<>(List.of(" Subgroups ", "", "  "));
        children.add(null);
        answerWith(List.of(), children);

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("Subgroups"), presentedChildTitles());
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

    /** An expansion without an overview counts as a failed request (4c: empty content). */
    @Test
    void createsNothingWhenOverviewIsBlank() {
        answerWith("", List.of("Sets"), List.of("Subgroups"));

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals("Couldn't reach the AI service", presenter.failMessage);
        assertEquals(0, repo.saves);
        assertNull(presenter.success);
    }

    /** No result at all also counts as a failed request. */
    @Test
    void createsNothingWhenResultIsNull() {
        answerWith(null, null, null);

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals("Couldn't reach the AI service", presenter.failMessage);
        assertEquals(0, repo.saves);
    }

    /** Without an LLM provider the settings screen is requested, and nothing is created. */
    @Test
    void asksForSettingsWhenNoProviderIsSet() {
        llm.failWithMissingSettings();

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("missingSettings"), presenter.calls);
        assertEquals(0, repo.saves);
    }

    /** If the save fails, the topic is still shown, then the save error (UC-12 3a). */
    @Test
    void showsTopicThenSaveErrorWhenSaveFails() {
        answerWith(List.of("Sets"), List.of("Subgroups"));
        repo.saveFailure = new RepositoryException("disk full");

        interactor.execute(new CreateTopicInputData("Groups"));

        assertEquals(List.of("success", "fail"), presenter.calls);
        assertEquals("Couldn't save your changes", presenter.failMessage);
        assertEquals(3, presenter.success.topic().nodes().size());
    }

    /** Repository that records saves and can be made to fail. */
    private static final class FakeRepo implements TopicRepository {
        private Topic saved;
        private int saves;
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
        private final List<String> calls = new ArrayList<>();
        private CreateTopicOutputData success;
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
