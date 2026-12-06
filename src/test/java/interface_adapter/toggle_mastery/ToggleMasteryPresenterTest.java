package interface_adapter.toggle_mastery;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import use_case.toggle_mastery.ToggleMasteryOutputData;

/** Tests for {@link ToggleMasteryPresenter}. */
class ToggleMasteryPresenterTest {

    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** The presenter under test. */
    private ToggleMasteryPresenter presenter;

    /** The root, unvisited, on the graph. */
    private final NodeDto root = node("r", "UNVISITED");
    /** The root's child, visited, on the graph. */
    private final NodeDto child = node("c", "VISITED");

    @BeforeEach
    void setUp() {
        topicViewModel = new TopicViewModel();
        nodeDetailViewModel = new NodeDetailViewModel();
        presenter = new ToggleMasteryPresenter(nodeDetailViewModel, topicViewModel);

        topicViewModel.setState(TopicViewState.empty()
                .withTopic(new TopicDto("t", "r", List.of(root, child), List.of())));
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(child, List.of(root), List.of()));
    }

    private static NodeDto node(String id, String state) {
        return new NodeDto(id, "Title " + id, "", state, false);
    }

    private static String graphState(TopicViewState state, String id) {
        for (NodeDto n : state.topic().nodes()) {
            if (n.nodeId().equals(id)) {
                return n.state();
            }
        }
        return null;
    }

    @Test
    void successUpdatesNodeOnGraph() {
        presenter.prepareSuccessView(new ToggleMasteryOutputData("c", "MASTERED"));

        assertEquals("MASTERED", graphState(topicViewModel.getState(), "c"));
        assertEquals("UNVISITED", graphState(topicViewModel.getState(), "r"));
    }

    @Test
    void successUpdatesOpenedNodeInDetailPanel() {
        presenter.prepareSuccessView(new ToggleMasteryOutputData("c", "MASTERED"));

        assertEquals("MASTERED", nodeDetailViewModel.getState().openedNode().state());
        assertEquals("UNVISITED", nodeDetailViewModel.getState().openedPrereqs().get(0).state());
    }

    @Test
    void successKeepsOtherFieldsOfTheNode() {
        NodeDto full = new NodeDto("c", "Base case", "overview", "VISITED", true);
        topicViewModel.setState(TopicViewState.empty()
                .withTopic(new TopicDto("t", "r", List.of(root, full), List.of())));

        presenter.prepareSuccessView(new ToggleMasteryOutputData("c", "MASTERED"));

        NodeDto updated = topicViewModel.getState().topic().nodes().get(1);
        assertEquals(new NodeDto("c", "Base case", "overview", "MASTERED", true), updated);
    }

    @Test
    void successUpdatesNeighbourListedInDetailPanel() {
        presenter.prepareSuccessView(new ToggleMasteryOutputData("r", "MASTERED"));

        NodeDetailViewState detail = nodeDetailViewModel.getState();
        assertEquals("VISITED", detail.openedNode().state());
        assertEquals("MASTERED", detail.openedPrereqs().get(0).state());
    }

    @Test
    void successWithNoNodeOpenDoesNotFail() {
        nodeDetailViewModel.setState(NodeDetailViewState.empty());

        assertDoesNotThrow(() ->
                presenter.prepareSuccessView(new ToggleMasteryOutputData("c", "MASTERED")));
        assertNull(nodeDetailViewModel.getState().openedNode());
        assertEquals("MASTERED", graphState(topicViewModel.getState(), "c"));
    }

    @Test
    void successClearsPreviousErrors() {
        topicViewModel.setState(topicViewModel.getState().withError("Couldn't set the state"));
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError("old"));

        presenter.prepareSuccessView(new ToggleMasteryOutputData("c", "MASTERED"));

        assertNull(topicViewModel.getState().errorMessage());
        assertNull(nodeDetailViewModel.getState().errorMessage());
    }

    @Test
    void successForNodeNotOnGraphThrows() {
        assertThrows(java.util.NoSuchElementException.class,
                () -> presenter.prepareSuccessView(new ToggleMasteryOutputData("zzz", "MASTERED")));
    }

    @Test
    void failureShowsErrorOnGraphScreen() {
        presenter.prepareFailView("Couldn't set the state");

        assertEquals("Couldn't set the state", topicViewModel.getState().errorMessage());
    }

    @Test
    void failureLeavesStatesUnchanged() {
        presenter.prepareFailView("Concept not found");

        assertEquals("VISITED", graphState(topicViewModel.getState(), "c"));
        assertEquals("VISITED", nodeDetailViewModel.getState().openedNode().state());
    }
}
