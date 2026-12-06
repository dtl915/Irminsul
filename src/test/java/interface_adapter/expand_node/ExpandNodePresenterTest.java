package interface_adapter.expand_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import use_case.expand_node.ExpandNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link ExpandNodePresenter}: what the screens show after UC-2. */
class ExpandNodePresenterTest {

    /** The root. */
    private static final NodeDto ROOT = new NodeDto("r", "Groups", "overview", "VISITED", true);
    /** The node being expanded, before. */
    private static final NodeDto NODE = new NodeDto("n", "Subgroups", "", "UNVISITED", false);
    /** The node being expanded, after. */
    private static final NodeDto EXPANDED = new NodeDto("n", "Subgroups", "new overview", "VISITED", true);
    /** A new prerequisite of the node. */
    private static final NodeDto PREREQ = new NodeDto("p", "Sets", "", "UNVISITED", false);
    /** A new child of the node. */
    private static final NodeDto CHILD = new NodeDto("c", "Normal subgroups", "", "UNVISITED", false);
    /** The edge from the root to the node. */
    private static final EdgeDto ROOT_TO_NODE = new EdgeDto("r", "n");
    /** The new edge from the prerequisite to the node. */
    private static final EdgeDto PREREQ_TO_NODE = new EdgeDto("p", "n");
    /** The new edge from the node to the child. */
    private static final EdgeDto NODE_TO_CHILD = new EdgeDto("n", "c");

    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** The notice banner's view model. */
    private NoticeViewModel noticeVm;
    /** The presenter under test. */
    private ExpandNodePresenter presenter;

    /** Shows a graph of the root and its unexpanded child "Subgroups". */
    @BeforeEach
    void setUp() {
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();
        noticeVm = new NoticeViewModel();
        presenter = new ExpandNodePresenter(topicVm, detailVm, noticeVm);

        TopicDto topic = new TopicDto("t", "r", List.of(ROOT, NODE), List.of(ROOT_TO_NODE));
        TopicViewState shown = TopicViewState.empty().withTopic(topic);
        topicVm.setState(shown);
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

    /** The expanded node is selected and any old error is cleared. */
    @Test
    void successSelectsTheNodeAndClearsTheError() {
        TopicViewState withError = topicVm.getState().withError("old error");
        topicVm.setState(withError);

        presenter.prepareSuccessView(expansion());

        assertEquals("n", topicVm.getState().selectedNodeId());
        assertNull(topicVm.getState().errorMessage());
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

    /** Without an LLM provider the notice offers the settings screen; the graph and panel are left alone. */
    @Test
    void missingSettingsShowsNoticeAndLeavesViewsAlone() {
        TopicViewState graphBefore = topicVm.getState();
        NodeDetailViewState detailBefore = detailVm.getState();

        presenter.prepareMissingSettingsView();

        assertTrue(noticeVm.getState().offerSettings());
        assertEquals(NoticeViewState.empty().withMissingSettings(), noticeVm.getState());
        assertEquals(graphBefore, topicVm.getState());
        assertEquals(detailBefore, detailVm.getState());
    }

    /**
     * A save failure still shows the expansion, and puts the message in the
     * graph's save warning, not its error: the expansion didn't fail.
     */
    @Test
    void saveFailureShowsTheExpansionWithASaveWarning() {
        presenter.prepareSaveFailedView(expansion(), "Couldn't save your changes");

        TopicViewState graph = topicVm.getState();
        assertEquals(List.of(ROOT, EXPANDED, PREREQ, CHILD), graph.topic().nodes());
        assertEquals("n", graph.selectedNodeId());
        assertEquals("Couldn't save your changes", graph.saveWarning());
        assertNull(graph.errorMessage());
        assertEquals(EXPANDED, detailVm.getState().openedNode());
    }

    /** A saved expansion has no save warning. */
    @Test
    void successHasNoSaveWarning() {
        presenter.prepareSuccessView(expansion());

        assertNull(topicVm.getState().saveWarning());
    }
}
