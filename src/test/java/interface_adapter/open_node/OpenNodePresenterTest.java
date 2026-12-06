package interface_adapter.open_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.delete_node.DeleteConfirmationData;
import use_case.open_node.OpenNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link OpenNodePresenter}: what the detail panel and the graph show after UC-3. */
class OpenNodePresenterTest {

    /** The root, not yet visited. */
    private static final NodeDto ROOT_UNVISITED = new NodeDto("r", "Groups", "ov", "UNVISITED", true);
    /** The root, visited. */
    private static final NodeDto ROOT_VISITED = new NodeDto("r", "Groups", "ov", "VISITED", true);
    /** The root's child. */
    private static final NodeDto CHILD = new NodeDto("c", "Subgroups", "", "UNVISITED", false);
    /** The root's prerequisite. */
    private static final NodeDto PRE = new NodeDto("p", "Sets", "", "UNVISITED", false);

    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The presenter under test. */
    private OpenNodePresenter presenter;

    /** Opens a graph of three nodes (p -> r -> c) in which r is still unvisited. */
    @BeforeEach
    void setUp() {
        detailVm = new NodeDetailViewModel();
        topicVm = new TopicViewModel();
        topicVm.setState(topicVm.getState().withTopic(new TopicDto("t", "r",
                List.of(ROOT_UNVISITED, CHILD, PRE),
                List.of(new EdgeDto("r", "c"), new EdgeDto("p", "r")))));
        presenter = new OpenNodePresenter(detailVm, topicVm);
    }

    /** On success the detail panel shows the node, its prerequisites and its children, with no error. */
    @Test
    void successOpensNodeInDetailPanel() {
        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        assertEquals(ROOT_VISITED, detailVm.getState().openedNode());
        assertEquals(List.of(PRE), detailVm.getState().openedPrereqs());
        assertEquals(List.of(CHILD), detailVm.getState().openedChildren());
        assertNull(detailVm.getState().errorMessage());
    }

    /** On success the node's new progress state replaces the old one in the graph. */
    @Test
    void successUpdatesNodeStateInGraph() {
        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        assertEquals(List.of(ROOT_VISITED, CHILD, PRE), topicVm.getState().topic().nodes());
    }

    /** On success the graph's selection and a pending delete confirmation are left as they were. */
    @Test
    void successKeepsSelectionAndPendingDelete() {
        topicVm.setState(topicVm.getState().withSelection("c")
                .withPendingDelete("c", List.of(new DeleteConfirmationData("c", "Subgroups"))));

        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        assertEquals("c", topicVm.getState().selectedNodeId());
        assertEquals("c", topicVm.getState().pendingDeleteTargetId());
        assertEquals(List.of(new DeleteConfirmationData("c", "Subgroups")), topicVm.getState().pendingDelete());
    }

    /** A save error after a success keeps the opened node on screen and adds the error. */
    @Test
    void saveErrorAfterSuccessKeepsOpenedNode() {
        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        presenter.prepareFailView("Couldn't save your changes");

        assertEquals(ROOT_VISITED, detailVm.getState().openedNode());
        assertEquals("Couldn't save your changes", detailVm.getState().errorMessage());
        assertEquals(List.of(ROOT_VISITED, CHILD, PRE), topicVm.getState().topic().nodes());
    }

    /** On failure the error appears in the detail panel and the graph's selection is unchanged. */
    @Test
    void failShowsErrorInDetailPanel() {
        presenter.prepareFailView("Concept not found");

        assertEquals("Concept not found", detailVm.getState().errorMessage());
        assertNull(topicVm.getState().selectedNodeId());
    }
}
