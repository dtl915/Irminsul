package interface_adapter.delete_node;   // match presenter's package

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Edge;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import java.util.List;

import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeOutputData;
import use_case.share.ConversationDto;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

class DeleteNodePresenterTest {

    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** The conversation panel's view model. */
    private ConversationViewModel conversationViewModel;
    /** The presenter under test. */
    private DeleteNodePresenter presenter;

    // Graph on screen:  P -> R -> C -> D   (R is the root, P its prerequisite)
    /** Node P, the prerequisite of R. */
    private final NodeDto p = node("p", "Functions");
    /** Node R, the root. */
    private final NodeDto r = node("r", "Recursion");
    /** Node C, the child of R. */
    private final NodeDto c = node("c", "Base case");
    /** Node D, the child of C. */
    private final NodeDto d = node("d", "Stopping condition");

    @BeforeEach
    void setUp() {
        topicViewModel = new TopicViewModel();
        nodeDetailViewModel = new NodeDetailViewModel();
        conversationViewModel = new ConversationViewModel();
        presenter = new DeleteNodePresenter(topicViewModel, nodeDetailViewModel, conversationViewModel);

        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto("t",
                "r", List.of(p, r, c, d), List.of(edge("p", "r"), edge("r", "c"), edge("c", "d")))));
        // Detail panel: the root is open, with its prerequisite and child listed
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(r, List.of(p), List.of(c)));
    }

    private static NodeDto node(String id, String title) {
        return new NodeDto(id, title, "", "UNVISITED", false);
    }

    private void openConversationOf(String nodeId) {
        conversationViewModel.setState(ConversationViewState.empty()
                .withConversation(new ConversationDto(nodeId, List.of())));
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

        // ---------- second round: success ----------

    @Test
    void successRemovesNodesAndTheirEdgesFromGraph() {
        presenter.prepareSuccessView(removed("c", "d"));

        TopicDto graph = topicViewModel.getState().topic();
        assertEquals(List.of(p, r), graph.nodes());
        assertEquals(List.of(edge("p", "r")), graph.edges());
    }

    @Test
    void successClosesTheWarning() {
        topicViewModel.setState(topicViewModel.getState().withPendingDelete("c", warningFor(c, d)));

        presenter.prepareSuccessView(removed("c", "d"));

        assertFalse(topicViewModel.getState().hasPendingDelete());
    }

    @Test
    void successClearsSelectionIfTheSelectedNodeWasRemoved() {
        topicViewModel.setState(topicViewModel.getState().withSelection("d"));

        presenter.prepareSuccessView(removed("c", "d"));

        assertNull(topicViewModel.getState().selectedNodeId());
    }

    @Test
    void successRemovesDeletedNeighboursFromOpenPanel() {
        presenter.prepareSuccessView(removed("c", "d"));

        NodeDetailViewState detail = nodeDetailViewModel.getState();
        assertEquals(r, detail.openedNode());            // the open node stays
        assertEquals(List.of(), detail.openedChildren());
        assertEquals(List.of(p), detail.openedPrereqs());
    }

    @Test
    void successClearsPanelIfTheOpenNodeWasRemoved() {
        nodeDetailViewModel.setState(NodeDetailViewState.empty()
                .withNewOpenedNode(c, List.of(r), List.of(d)));

        presenter.prepareSuccessView(removed("c", "d"));

        assertNull(nodeDetailViewModel.getState().openedNode());
    }

    @Test
    void successClearsConversationIfItsNodeWasRemoved() {
        openConversationOf("d");

        presenter.prepareSuccessView(removed("c", "d"));

        assertEquals(ConversationViewState.empty(), conversationViewModel.getState());
    }

    @Test
    void successKeepsConversationOfANodeThatStays() {
        openConversationOf("r");
        ConversationViewState before = conversationViewModel.getState();

        presenter.prepareSuccessView(removed("c", "d"));

        assertEquals(before, conversationViewModel.getState());
    }

    @Test
    void successWithNoTopicOnScreenDoesNotFail() {
        topicViewModel.setState(TopicViewState.empty().withPendingDelete("c", warningFor(c)));

        assertDoesNotThrow(() -> presenter.prepareSuccessView(removed("c")));
        assertFalse(topicViewModel.getState().hasPendingDelete());
    }

    // ---------- failure ----------

    @Test
    void failureClosesTheWarningAndShowsError() {
        topicViewModel.setState(topicViewModel.getState().withPendingDelete("c", warningFor(c, d)));

        presenter.prepareFailView("Couldn't delete the concept");

        assertFalse(topicViewModel.getState().hasPendingDelete());
        assertEquals("Couldn't delete the concept", nodeDetailViewModel.getState().errorMessage());
    }

    @Test
    void failureChangesNothingElse() {
        openConversationOf("c");
        ConversationViewState conversationBefore = conversationViewModel.getState();

        presenter.prepareFailView("The root concept can't be deleted");

        assertEquals(conversationBefore, conversationViewModel.getState());

        assertEquals(List.of(p, r, c, d), topicViewModel.getState().topic().nodes());
        assertEquals(r, nodeDetailViewModel.getState().openedNode());
        assertEquals(List.of(c), nodeDetailViewModel.getState().openedChildren());
    }
}
