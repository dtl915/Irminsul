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

class OpenNodePresenterTest {

    private static final NodeDto ROOT_UNVISITED = new NodeDto("r", "Groups", "ov", "UNVISITED", true);
    private static final NodeDto ROOT_VISITED = new NodeDto("r", "Groups", "ov", "VISITED", true);
    private static final NodeDto CHILD = new NodeDto("c", "Subgroups", "", "UNVISITED", false);
    private static final NodeDto PRE = new NodeDto("p", "Sets", "", "UNVISITED", false);

    private NodeDetailViewModel detailVm;
    private TopicViewModel topicVm;
    private OpenNodePresenter presenter;

    @BeforeEach
    void setUp() {
        detailVm = new NodeDetailViewModel();
        topicVm = new TopicViewModel();
        topicVm.setState(topicVm.getState().withTopic(new TopicDto("r",
                List.of(ROOT_UNVISITED, CHILD, PRE),
                List.of(new EdgeDto("r", "c"), new EdgeDto("p", "r")))));
        presenter = new OpenNodePresenter(detailVm, topicVm);
    }

    @Test
    void successOpensNodeInDetailPanel() {
        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        assertEquals(ROOT_VISITED, detailVm.getState().openedNode());
        assertEquals(List.of(PRE), detailVm.getState().openedPrereqs());
        assertEquals(List.of(CHILD), detailVm.getState().openedChildren());
        assertNull(detailVm.getState().errorMessage());
    }

    @Test
    void successUpdatesNodeStateInGraph() {
        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        assertEquals(List.of(ROOT_VISITED, CHILD, PRE), topicVm.getState().topic().nodes());
    }

    @Test
    void successKeepsSelectionAndPendingDelete() {
        topicVm.setState(topicVm.getState().withSelection("c")
                .withPendingDelete("c", List.of(new DeleteConfirmationData("c", "Subgroups"))));

        presenter.prepareSuccessView(new OpenNodeOutputData(ROOT_VISITED, List.of(PRE), List.of(CHILD)));

        assertEquals("c", topicVm.getState().selectedNodeId());
        assertEquals("c", topicVm.getState().pendingDeleteTargetId());
        assertEquals(List.of(new DeleteConfirmationData("c", "Subgroups")), topicVm.getState().pendingDelete());
    }

    @Test
    void failShowsErrorInDetailPanel() {
        presenter.prepareFailView("This concept has not been expanded yet");

        assertEquals("This concept has not been expanded yet", detailVm.getState().errorMessage());
        assertNull(topicVm.getState().selectedNodeId());
    }
}
