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
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;

/** Tests for {@link ExpandNodeInteractor}, use case UC-2. */
class ExpandNodeInteractorTest {

    private static final String OVERVIEW = "A subgroup is a subset that is itself a group.";

    private ConceptNode root;
    private ConceptNode subgroups;
    private Topic topic;
    private FakeRepo repo;
    private FakeLLMGateway llm;
    private FakePresenter presenter;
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
        interactor = new ExpandNodeInteractor(repo, llm, new ChildTitlesContextBuilder(), presenter);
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

    /** Expands "Subgroups". */
    private void expandSubgroups() {
        ExpandNodeInputData input = new ExpandNodeInputData(subgroups.getId());
        interactor.execute(input);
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

    /** The LLM is asked once, with the context of the node being expanded. */
    @Test
    void sendsTheNodesContext() {
        answerWith(List.of(), List.of());

        expandSubgroups();

        assertEquals(List.of("expand"), llm.calls);
        ConceptContext expected = new ConceptContext("Subgroups", "", List.of());
        assertEquals(List.of(expected), llm.contexts);
    }

    /** The topic is saved once after the expansion. */
    @Test
    void savesTheTopicOnce() {
        answerWith(List.of("Sets"), List.of("Normal subgroups"));

        expandSubgroups();

        assertEquals(1, repo.saves);
        assertEquals(topic, repo.saved);
    }

    /** More than 5 children makes the interactor ask once more, and the revised result is used (3a). */
    @Test
    void asksOnceMoreWhenTooManyChildren() {
        answerWith(List.of(), titles("Child", 7));
        answerWith(List.of(), titles("Child", 4));

        expandSubgroups();

        assertEquals(List.of("expand", "reExpand"), llm.calls);
        assertEquals(titles("Child", 4), childTitlesOf(subgroups));
    }

    /** More than 5 prerequisites also makes the interactor ask once more (3a). */
    @Test
    void asksOnceMoreWhenTooManyPrereqs() {
        answerWith(titles("Prereq", 6), List.of());
        answerWith(titles("Prereq", 2), List.of());

        expandSubgroups();

        assertEquals(List.of("expand", "reExpand"), llm.calls);
        assertEquals(titles("Prereq", 2), presentedNewTitles());
    }

    /** If the revised result is still too long, it is accepted as is (3a). */
    @Test
    void acceptsRevisedResultEvenIfStillTooLong() {
        answerWith(List.of(), titles("Child", 8));
        answerWith(List.of(), titles("Child", 6));

        expandSubgroups();

        assertEquals(List.of("expand", "reExpand"), llm.calls);
        assertEquals(titles("Child", 6), childTitlesOf(subgroups));
    }

    /** If asking again fails, the first result is used rather than expanding nothing. */
    @Test
    void usesFirstResultWhenAskingAgainFails() {
        answerWith(List.of(), titles("Child", 6));
        answerWith("", List.of(), List.of());

        expandSubgroups();

        assertEquals(titles("Child", 6), childTitlesOf(subgroups));
        assertTrue(subgroups.isExpanded());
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

    /** Blank titles from the LLM are skipped, and the others are stripped. */
    @Test
    void skipsBlankTitlesFromTheLlm() {
        List<String> children = new ArrayList<>(List.of(" Normal subgroups ", "", "  "));
        children.add(null);
        answerWith(null, children);

        expandSubgroups();

        assertEquals(List.of("Normal subgroups"), childTitlesOf(subgroups));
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

    /** An expansion without an overview counts as a failed request (3c: empty content). */
    @Test
    void leavesGraphUnchangedWhenOverviewIsBlank() {
        answerWith(" ", List.of("Sets"), List.of("Normal subgroups"));

        expandSubgroups();

        assertEquals("Couldn't reach the AI service", presenter.failMessage);
        assertGraphUnchanged();
    }

    /** No result at all also counts as a failed request (3c). */
    @Test
    void leavesGraphUnchangedWhenResultIsNull() {
        answerWith(null, null, null);

        expandSubgroups();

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
        assertTrue(llm.calls.isEmpty());
    }

    /** An unknown node can't be expanded. */
    @Test
    void failsForAnUnknownNode() {
        interactor.execute(new ExpandNodeInputData("no-such-node"));

        assertEquals("This concept can't be expanded", presenter.failMessage);
        assertTrue(llm.calls.isEmpty());
        assertEquals(0, repo.saves);
    }

    /** An already expanded node can't be expanded again (UC-2 precondition). */
    @Test
    void failsForAnAlreadyExpandedNode() {
        interactor.execute(new ExpandNodeInputData(root.getId()));

        assertEquals("This concept can't be expanded", presenter.failMessage);
        assertTrue(llm.calls.isEmpty());
        assertEquals(0, repo.saves);
    }

    /** If the save fails, the expansion is still shown, then the save error (UC-12 3a). */
    @Test
    void showsExpansionThenSaveErrorWhenSaveFails() {
        answerWith(List.of("Sets"), List.of("Normal subgroups"));
        repo.saveFailure = new RepositoryException("disk full");

        expandSubgroups();

        assertEquals(List.of("success", "fail"), presenter.calls);
        assertEquals("Couldn't save your changes", presenter.failMessage);
        assertEquals(2, presenter.success.newNodes().size());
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
        private Topic current;
        private Topic saved;
        private int saves;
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
        private final List<String> calls = new ArrayList<>();
        private ExpandNodeOutputData success;
        private String failMessage;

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
        public void prepareMissingSettingsView() {
            calls.add("missingSettings");
        }
    }
}
