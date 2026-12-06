package use_case.expand_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;

/** Tests for {@link ExpandNodeInteractor}, use case UC-2. */
class ExpandNodeInteractorTest {

    /** The node's overview in the LLM's answer. */
    private static final String OVERVIEW = "A subgroup is a subset that is itself a group.";

    /** The topic's root. */
    private ConceptNode root;
    /** The node the test expands. */
    private ConceptNode subgroups;
    /** The topic used in the test. */
    private Topic topic;
    /** The topic repository the use case uses. */
    private FakeRepo repo;
    /** Stands in for the LLM. */
    private FakeLLMGateway llm;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private ExpandNodeInteractor interactor;

    /**
     * Opens a topic whose root "Groups" is expanded and has one unexpanded
     * child, "Subgroups", which is the node the tests expand.
     */
    @BeforeEach
    void setUp() {
        root = new ConceptNode("Groups");
        root.setOverview("A group is a set with an associative operation.");
        root.markVisited();
        root.markExpanded();
        topic = new Topic("Groups", root);
        subgroups = new ConceptNode("Subgroups");
        topic.addChild(root.getId(), subgroups);

        repo = new FakeRepo(topic);
        llm = new FakeLLMGateway();
        presenter = new FakePresenter();
        interactor = new ExpandNodeInteractor(repo, llm, presenter);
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

    /** Expands "Subgroups". */
    private void expandSubgroups() {
        ExpandNodeInputData input = new ExpandNodeInputData(subgroups.getId());
        interactor.execute(input);
    }

    /**
     * Collects the titles of the new nodes the presenter was given.
     *
     * @return the titles, in order
     */
    private List<String> presentedNewTitles() {
        List<String> result = new ArrayList<>();
        for (NodeDto node : presenter.success.newNodes()) {
            result.add(node.title());
        }
        return result;
    }

    /**
     * Collects the titles of a node's prerequisites in the topic.
     *
     * @param node the node
     * @return the titles, in edge order
     */
    private List<String> prereqTitlesOf(ConceptNode node) {
        List<String> result = new ArrayList<>();
        for (ConceptNode prereq : topic.getPrereqs(node.getId())) {
            result.add(prereq.getTitle());
        }
        return result;
    }

    /**
     * Collects the titles of a node's children in the topic.
     *
     * @param node the node
     * @return the titles, in edge order
     */
    private List<String> childTitlesOf(ConceptNode node) {
        List<String> result = new ArrayList<>();
        for (ConceptNode child : topic.getChildren(node.getId())) {
            result.add(child.getTitle());
        }
        return result;
    }

    /** The overview goes on the node; prerequisites become its parents and sub-concepts its children. */
    @Test
    void addsOverviewPrereqsAndChildrenToTheNode() {
        answerWith(List.of("Sets", "Cosets"), List.of("Normal subgroups", "Cyclic subgroups"));

        expandSubgroups();

        assertEquals(OVERVIEW, subgroups.getOverview());
        assertEquals(List.of("Groups", "Sets", "Cosets"), prereqTitlesOf(subgroups));
        assertEquals(List.of("Normal subgroups", "Cyclic subgroups"), childTitlesOf(subgroups));
        assertEquals(6, topic.getNodes().size());
    }

    /** The output holds the expanded node, the new nodes (prerequisites first) and their new edges. */
    @Test
    void presentsTheNodeAndOnlyTheNewNodesAndEdges() {
        answerWith(List.of("Sets"), List.of("Normal subgroups"));

        expandSubgroups();

        ExpandNodeOutputData output = presenter.success;
        assertEquals(NodeDto.from(subgroups), output.node());
        assertEquals(List.of("Sets", "Normal subgroups"), presentedNewTitles());

        String nodeId = subgroups.getId();
        String prereqId = output.newNodes().get(0).nodeId();
        String childId = output.newNodes().get(1).nodeId();
        EdgeDto prereqEdge = new EdgeDto(prereqId, nodeId);
        EdgeDto childEdge = new EdgeDto(nodeId, childId);
        assertEquals(List.of(prereqEdge, childEdge), output.newEdges());
        assertEquals(List.of("success"), presenter.calls);
    }

    /** The node becomes visited and expanded; the new nodes are unvisited and unexpanded. */
    @Test
    void marksNodeVisitedAndExpandedButNotTheNewNodes() {
        answerWith(List.of("Sets"), List.of("Normal subgroups"));

        expandSubgroups();

        assertEquals(ConceptNode.States.VISITED, subgroups.getState());
        assertTrue(subgroups.isExpanded());
        for (NodeDto node : presenter.success.newNodes()) {
            assertEquals("UNVISITED", node.state(), node.title());
            assertFalse(node.expanded(), node.title());
        }
    }

    /** Expanding never lowers progress: a mastered node stays mastered. */
    @Test
    void keepsAMasteredNodeMastered() {
        subgroups.markMastered();
        answerWith(List.of(), List.of("Normal subgroups"));

        expandSubgroups();

        assertEquals(ConceptNode.States.MASTERED, subgroups.getState());
        assertTrue(subgroups.isExpanded());
    }

    /** The LLM is asked once, for the node being expanded. */
    @Test
    void asksTheLlmOnceForTheNode() {
        answerWith(List.of(), List.of());

        expandSubgroups();

        assertEquals(List.of("expand"), llm.calls());
        assertEquals(List.of(subgroups.getId()), llm.expandedNodeIds());
    }

    /** The topic is saved once after the expansion. */
    @Test
    void savesTheTopicOnce() {
        answerWith(List.of("Sets"), List.of("Normal subgroups"));

        expandSubgroups();

        assertEquals(1, repo.saves);
        assertEquals(topic, repo.saved);
    }

    /** Zero sub-concepts make the node a leaf: expanded, with its overview and prerequisites (3b). */
    @Test
    void zeroChildrenMakesTheNodeALeaf() {
        answerWith(List.of("Sets"), List.of());

        expandSubgroups();

        assertTrue(subgroups.isExpanded());
        assertEquals(OVERVIEW, subgroups.getOverview());
        assertTrue(topic.getChildren(subgroups.getId()).isEmpty());
        assertEquals(List.of("Sets"), presentedNewTitles());
        assertEquals(1, repo.saves);
    }

    /** If the LLM fails, an error is shown and the graph is unchanged (3c). */
    @Test
    void leavesGraphUnchangedWhenServiceFails() {
        llm.failWithLlmError();

        expandSubgroups();

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Couldn't reach the AI service", presenter.failMessage);
        assertGraphUnchanged();
    }

    /** Without an LLM provider the settings screen is requested, and the graph is unchanged. */
    @Test
    void asksForSettingsWhenNoProviderIsSet() {
        llm.failWithMissingSettings();

        expandSubgroups();

        assertEquals(List.of("missingSettings"), presenter.calls);
        assertGraphUnchanged();
    }

    /** With no topic open, an error is shown and the LLM isn't called. */
    @Test
    void failsWhenNoTopicIsOpen() {
        repo.current = null;

        expandSubgroups();

        assertEquals("No topic is open", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
    }

    /** An unknown node can't be expanded. */
    @Test
    void failsForAnUnknownNode() {
        interactor.execute(new ExpandNodeInputData("no-such-node"));

        assertEquals("This concept can't be expanded", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
        assertEquals(0, repo.saves);
    }

    /** An already expanded node can't be expanded again (UC-2 precondition). */
    @Test
    void failsForAnAlreadyExpandedNode() {
        interactor.execute(new ExpandNodeInputData(root.getId()));

        assertEquals("This concept can't be expanded", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
        assertEquals(0, repo.saves);
    }

    /**
     * If only the save fails, the expansion is shown with a save warning, never
     * as a failed expansion (UC-12 3a).
     */
    @Test
    void showsExpansionWithSaveWarningWhenSaveFails() {
        answerWith(List.of("Sets"), List.of("Normal subgroups"));
        repo.saveFailure = new RepositoryException("disk full");

        expandSubgroups();

        assertEquals(List.of("saveFailed"), presenter.calls);
        assertEquals("Couldn't save your changes", presenter.saveFailMessage);
        assertEquals(2, presenter.saveFailed.newNodes().size());
        assertNull(presenter.failMessage);
        assertTrue(subgroups.isExpanded());
    }

    /** Checks that "Subgroups" is still unexpanded and the topic has its original two nodes and one edge. */
    private void assertGraphUnchanged() {
        assertFalse(subgroups.isExpanded());
        assertEquals(ConceptNode.States.UNVISITED, subgroups.getState());
        assertEquals(2, topic.getNodes().size());
        Edge onlyEdge = new Edge(root.getId(), subgroups.getId());
        assertEquals(List.of(onlyEdge), topic.getEdges());
        assertEquals(0, repo.saves);
        assertNull(presenter.success);
    }

    /** Repository that holds a current topic, records saves and can be made to fail. */
    private static final class FakeRepo implements TopicRepository {
        /** The topic the repository returns as current. */
        private Topic current;
        /** The topic last saved. */
        private Topic saved;
        /** How many times the topic was saved. */
        private int saves;
        /** Thrown when saving, if set. */
        private RepositoryException saveFailure;

        /**
         * Creates the repository with a topic open.
         *
         * @param current the current topic
         */
        private FakeRepo(Topic current) {
            this.current = current;
        }

        @Override
        public Topic getCurrentTopic() {
            if (current == null) {
                throw new IllegalStateException("no topic is open");
            }
            return current;
        }

        @Override
        public void save(Topic topic) {
            if (saveFailure != null) {
                throw saveFailure;
            }
            saves++;
            saved = topic;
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
    private static final class FakePresenter implements ExpandNodeOutputBoundary {
        /** The calls made to the fakes, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The success output reported, or null. */
        private ExpandNodeOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;
        /** The output reported with a save failure, or null. */
        private ExpandNodeOutputData saveFailed;
        /** The save failure message reported, or null. */
        private String saveFailMessage;

        @Override
        public void prepareSuccessView(ExpandNodeOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }

        @Override
        public void prepareSaveFailedView(ExpandNodeOutputData outputData, String message) {
            calls.add("saveFailed");
            saveFailed = outputData;
            saveFailMessage = message;
        }

        @Override
        public void prepareMissingSettingsView() {
            calls.add("missingSettings");
        }
    }
}
