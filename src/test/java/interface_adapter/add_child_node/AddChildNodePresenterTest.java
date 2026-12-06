package interface_adapter.add_child_node;   // match presenter's package

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import entity.Edge;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import use_case.add_child_node.AddChildNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

import java.util.List;

class AddChildNodePresenterTest {

    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** The presenter under test. */
    private AddChildNodePresenter presenter;

    /** The root, on the graph. */
    private final NodeDto root = node("r", "Recursion");
    /** The root's child, on the graph. */
    private final NodeDto child = node("c", "Base case");
    /** The node the use case adds. */
    private final NodeDto added = node("n", "Tail recursion");

    @BeforeEach
    void setUp() {
        topicViewModel = new TopicViewModel();
        nodeDetailViewModel = new NodeDetailViewModel();
        presenter = new AddChildNodePresenter(topicViewModel, nodeDetailViewModel);

        // Graph: Recursion -> Base case. Detail panel: Recursion is open.
        topicViewModel.setState(TopicViewState.empty().withTopic(
                new TopicDto("t", "r", List.of(root, child), List.of(edge("r", "c")))));
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(root, List.of(), List.of(child)));
    }

    private static NodeDto node(String id, String title) {
        return new NodeDto(id, title, "", "UNVISITED", false);
    }

    private static EdgeDto edge(String from, String to) {
        return EdgeDto.from(new Edge(from, to));
    }

    // The new node "n" added under the given parent.
    private static AddChildNodeOutputData addToParent(String parentId) {
        return new AddChildNodeOutputData(node("n", "Tail recursion"), edge(parentId, "n"));
    }


    // ---------- detail panel ----------

    @Test
    void successAddsChildWhenParentIsOpen() {
        presenter.prepareSuccessView(addToParent("r"));

        assertEquals(List.of(child, added), nodeDetailViewModel.getState().openedChildren());
    }

    @Test
    void successLeavesPanelUnchangedWhenAnotherNodeIsOpen() {
        // The panel shows "Base case"; the new child goes under "Recursion".
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(child, List.of(root), List.of()));

        presenter.prepareSuccessView(addToParent("r"));

        assertEquals(List.of(), nodeDetailViewModel.getState().openedChildren());
    }

    @Test
    void successWithNothingOpenInPanelDoesNotFail() {
        nodeDetailViewModel.setState(NodeDetailViewState.empty());

        assertDoesNotThrow(() -> presenter.prepareSuccessView(addToParent("r")));
        assertNull(nodeDetailViewModel.getState().openedNode());
    }

    @Test
    void successClearsPreviousErrorWhenParentIsOpen() {
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError("Title can't be empty"));

        presenter.prepareSuccessView(addToParent("r"));

        assertNull(nodeDetailViewModel.getState().errorMessage());
    }


    // ---------- graph ----------

    @Test
    void successAddsNodeAndEdgeToGraph() {
        presenter.prepareSuccessView(addToParent("r"));

        TopicDto graph = topicViewModel.getState().topic();
        assertEquals(List.of(root, child, added), graph.nodes());
        assertTrue(graph.edges().contains(edge("r", "n")));
        assertTrue(graph.edges().contains(edge("r", "c")));          // old edge kept
    }

    @Test
    void successWithNoTopicOnScreenDoesNotFail() {
        topicViewModel.setState(TopicViewState.empty());

        assertDoesNotThrow(() -> presenter.prepareSuccessView(addToParent("r")));
        assertNull(topicViewModel.getState().topic());
    }


    // ---------- failure ----------

    @Test
    void failureShowsErrorInDetailPanel() {
        presenter.prepareFailView("Title can't be empty");

        assertEquals("Title can't be empty", nodeDetailViewModel.getState().errorMessage());
    }

    @Test
    void failureChangesNothingElse() {
        presenter.prepareFailView("Concept not found");

        assertEquals(List.of(root, child), topicViewModel.getState().topic().nodes());
        assertEquals(List.of(child), nodeDetailViewModel.getState().openedChildren());
    }
}
