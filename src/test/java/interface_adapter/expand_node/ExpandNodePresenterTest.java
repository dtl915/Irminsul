package interface_adapter.expand_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.expand_node.ExpandNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link ExpandNodePresenter}: what the screens show after UC-2. */
class ExpandNodePresenterTest {

    private static final NodeDto ROOT = new NodeDto("r", "Groups", "overview", "VISITED", true);
    private static final NodeDto NODE = new NodeDto("n", "Subgroups", "", "UNVISITED", false);
    private static final NodeDto EXPANDED = new NodeDto("n", "Subgroups", "new overview", "VISITED", true);
    private static final NodeDto PREREQ = new NodeDto("p", "Sets", "", "UNVISITED", false);
    private static final NodeDto CHILD = new NodeDto("c", "Normal subgroups", "", "UNVISITED", false);
    private static final EdgeDto ROOT_TO_NODE = new EdgeDto("r", "n");
    private static final EdgeDto PREREQ_TO_NODE = new EdgeDto("p", "n");
    private static final EdgeDto NODE_TO_CHILD = new EdgeDto("n", "c");

    private TopicViewModel topicVm;
    private NodeDetailViewModel detailVm;
    private ViewManagerModel viewManager;
    private ExpandNodePresenter presenter;

    /** Shows a graph of the root and its unexpanded child "Subgroups" on the graph screen. */
    @BeforeEach
    void setUp() {
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();
        viewManager = new ViewManagerModel();
        presenter = new ExpandNodePresenter(topicVm, detailVm, viewManager);

        TopicDto topic = new TopicDto("r", List.of(ROOT, NODE), List.of(ROOT_TO_NODE));
        TopicViewState shown = TopicViewState.empty().withTopic(topic);
        topicVm.setState(shown);
        viewManager.setState(ViewManagerModel.GRAPH);
    }

    /**
     * The output of expanding "Subgroups" into one prerequisite and one child.
     *
     * @return the output data
     */
    private static ExpandNodeOutputData expansion() {
        List<NodeDto> newNodes = List.of(PREREQ, CHILD);
        List<EdgeDto> newEdges = List.of(PREREQ_TO_NODE, NODE_TO_CHILD);
        return new ExpandNodeOutputData(EXPANDED, newNodes, newEdges);
    }

    /** The graph gains the new nodes and edges, and the old version of the node is replaced. */
    @Test
    void successAddsNewNodesAndEdgesAndReplacesTheNode() {
        presenter.prepareSuccessView(expansion());

        TopicDto topic = topicVm.getState().topic();
        assertEquals(List.of(ROOT, EXPANDED, PREREQ, CHILD), topic.nodes());
        assertEquals(List.of(ROOT_TO_NODE, PREREQ_TO_NODE, NODE_TO_CHILD), topic.edges());
    }

    /** The expanded node is selected, any old error is cleared, and the screen stays on the graph. */
    @Test
    void successSelectsTheNodeAndStaysOnTheGraph() {
        TopicViewState withError = topicVm.getState().withError("old error");
        topicVm.setState(withError);

        presenter.prepareSuccessView(expansion());

        assertEquals("n", topicVm.getState().selectedNodeId());
        assertNull(topicVm.getState().errorMessage());
        assertEquals(ViewManagerModel.GRAPH, viewManager.getState());
    }

    /** The detail panel holds the node with all its prerequisites, including its existing parent. */
    @Test
    void successLoadsTheNodeWithAllItsNeighbours() {
        presenter.prepareSuccessView(expansion());

        assertEquals(EXPANDED, detailVm.getState().openedNode());
        assertEquals(List.of(ROOT, PREREQ), detailVm.getState().openedPrereqs());
        assertEquals(List.of(CHILD), detailVm.getState().openedChildren());
    }

    /** A leaf (3b) is loaded with no children. */
    @Test
    void successForALeafHasNoChildren() {
        ExpandNodeOutputData leaf = new ExpandNodeOutputData(EXPANDED, List.of(), List.of());

        presenter.prepareSuccessView(leaf);

        assertEquals(List.of(ROOT), detailVm.getState().openedPrereqs());
        assertEquals(List.of(), detailVm.getState().openedChildren());
    }

    /** A failure shows the error on the graph and leaves the graph as it was. */
    @Test
    void failShowsErrorOnTheGraph() {
        TopicDto before = topicVm.getState().topic();

        presenter.prepareFailView("Couldn't reach the AI service");

        assertEquals("Couldn't reach the AI service", topicVm.getState().errorMessage());
        assertEquals(before, topicVm.getState().topic());
    }

    /** A save error after a success keeps the expansion on screen and adds the error. */
    @Test
    void saveErrorAfterSuccessKeepsTheExpansion() {
        presenter.prepareSuccessView(expansion());

        presenter.prepareFailView("Couldn't save your changes");

        assertEquals("Couldn't save your changes", topicVm.getState().errorMessage());
        assertEquals(4, topicVm.getState().topic().nodes().size());
    }

    /** Without an LLM provider the settings screen opens. */
    @Test
    void missingSettingsOpensSettings() {
        presenter.prepareMissingSettingsView();

        assertEquals(ViewManagerModel.SETTINGS, viewManager.getState());
    }
}
