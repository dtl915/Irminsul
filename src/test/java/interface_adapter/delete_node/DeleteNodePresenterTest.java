package interface_adapter.delete_node;   // match presenter's package

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import entity.Edge;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import java.util.List;

import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

class DeleteNodePresenterTest {

    private TopicViewModel topicViewModel;
    private NodeDetailViewModel nodeDetailViewModel;
    private DeleteNodePresenter presenter;

    // Graph on screen:  P -> R -> C -> D   (R is the root, P its prerequisite)
    private final NodeDto p = node("p", "Functions");
    private final NodeDto r = node("r", "Recursion");
    private final NodeDto c = node("c", "Base case");
    private final NodeDto d = node("d", "Stopping condition");

    @BeforeEach
    void setUp() {
        topicViewModel = new TopicViewModel();
        nodeDetailViewModel = new NodeDetailViewModel();
        presenter = new DeleteNodePresenter(topicViewModel, nodeDetailViewModel);

        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto(
                "r", List.of(p, r, c, d), List.of(edge("p", "r"), edge("r", "c"), edge("c", "d")))));
        // Detail panel: the root is open, with its prerequisite and child listed
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(r, List.of(p), List.of(c)));
    }

    private static NodeDto node(String id, String title) {
        return new NodeDto(id, title, "", "UNVISITED", false);
    }

    private static EdgeDto edge(String from, String to) {
        return EdgeDto.from(new Edge(from, to));
    }

    private static List<DeleteConfirmationData> warningFor(NodeDto... nodes) {
        return java.util.Arrays.stream(nodes)
                .map(n -> new DeleteConfirmationData(n.nodeId(), n.title()))     // CHECK constructor
                .toList();
    }

    private static DeleteNodeOutputData removed(String... ids) {
        return new DeleteNodeOutputData(List.of(ids));
    }

    // ---------- first round: confirmation ----------

    @Test
    void confirmationOpensTheWarning() {
        presenter.prepareConfirmationView("c", warningFor(c, d));

        TopicViewState state = topicViewModel.getState();
        assertTrue(state.hasPendingDelete());
        assertEquals("c", state.pendingDeleteTargetId());
        assertEquals(warningFor(c, d), state.pendingDelete());
    }

    @Test
    void confirmationRemovesNothing() {
        presenter.prepareConfirmationView("c", warningFor(c, d));

        assertEquals(List.of(p, r, c, d), topicViewModel.getState().topic().nodes());
        assertEquals(List.of(c), nodeDetailViewModel.getState().openedChildren());
    }


}