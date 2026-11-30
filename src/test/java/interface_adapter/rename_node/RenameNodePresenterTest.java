package interface_adapter.rename_node;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import java.util.List;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import use_case.rename_node.RenameNodeOutputData;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

class RenameNodePresenterTest {

    private TopicViewModel topicViewModel;
    private NodeDetailViewModel nodeDetailViewModel;
    private RenameNodePresenter presenter;

    private final NodeDto root = node("r", "Recursion");
    private final NodeDto child = node("c", "Base case");

    @BeforeEach
    void setUp() {
        topicViewModel = new TopicViewModel();
        nodeDetailViewModel = new NodeDetailViewModel();
        presenter = new RenameNodePresenter(topicViewModel, nodeDetailViewModel);

        // Graph shows root and child; the detail panel has the child open.
        topicViewModel.setState(TopicViewState.empty()
                .withTopic(new TopicDto("r", List.of(root, child), List.of())));
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(child, List.of(root), List.of()));
    }

    private static NodeDto node(String id, String title) {
        return new NodeDto(id, title, "", "UNVISITED", false);
    }

    private static String graphTitle(TopicViewState state, String id) {
        for (NodeDto n : state.topic().nodes()) {
            if (n.nodeId().equals(id)) {
                return n.title();
            }
        }
        return null;
    }

    // ---------- success ----------

    @Test
    void successRenamesNodeOnGraph() {
        presenter.prepareSuccessView(new RenameNodeOutputData(node("c", "Stopping condition")));

        TopicViewState state = topicViewModel.getState();
        assertEquals("Stopping condition", graphTitle(state, "c"));
        assertEquals("Recursion", graphTitle(state, "r")); // other nodes unchanged
    }

    @Test
    void successRenamesOpenedNodeInDetailPanel() {
        presenter.prepareSuccessView(new RenameNodeOutputData(node("c", "Stopping condition")));

        assertEquals("Stopping condition", nodeDetailViewModel.getState().openedNode().title());
    }

    @Test
    void successRenamesNodeListedAsNeighbour() {
        // The child is open; its prerequisite is the root, which gets renamed.
        presenter.prepareSuccessView(new RenameNodeOutputData(node("r", "Recursion basics")));

        NodeDetailViewState detail = nodeDetailViewModel.getState();
        assertEquals("Base case", detail.openedNode().title());
        assertEquals("Recursion basics", detail.openedPrereqs().get(0).title());
    }

    @Test
    void successClearsPreviousError() {
<<<<<<< HEAD
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError("Title can't be empty."));
=======
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError("Title can't be empty"));
>>>>>>> 0cdf714 (add presenter test for successful scenarios)

        presenter.prepareSuccessView(new RenameNodeOutputData(node("c", "Stopping condition")));

        assertNull(nodeDetailViewModel.getState().errorMessage());
    }

    @Test
    void successWithNoTopicOnScreenDoesNotFail() {
        topicViewModel.setState(TopicViewState.empty());

<<<<<<< HEAD
        assertDoesNotThrow(
                () -> presenter.prepareSuccessView(new RenameNodeOutputData(node("c", "Stopping condition"))));
        assertNull(topicViewModel.getState().topic());
    }

    // ---------- failure ----------

    @Test
    void failureShowsErrorInDetailPanel() {
        presenter.prepareFailView("Title can't be empty.");

        assertEquals("Title can't be empty.", nodeDetailViewModel.getState().errorMessage());
    }

    @Test
    void failureLeavesTitlesUnchanged() {
        presenter.prepareFailView("Concept not found.");

        assertEquals("Base case", nodeDetailViewModel.getState().openedNode().title());
        assertEquals("Base case", graphTitle(topicViewModel.getState(), "c"));
    }=======

    assertDoesNotThrow(() ->
                presenter.prepareSuccessView(new RenameNodeOutputData(node("c", "Stopping condition"))));
        assertNull(topicViewModel.getState().topic());
    }

    >>>>>>>0cdf714 (add presenter test for successful scenarios)
}
