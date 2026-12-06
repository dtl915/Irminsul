package interface_adapter.delete_node;

import java.util.List;
import java.util.Set;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeOutputBoundary;
import use_case.delete_node.DeleteNodeOutputData;

public final class DeleteNodePresenter implements DeleteNodeOutputBoundary {

    /** The topic graph's view model. */
    private final TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailViewModel;
    /** The conversation panel's view model. */
    private final ConversationViewModel conversationViewModel;

    /**
     * Creates the presenter.
     *
     * @param topicViewModel        the view model of the graph
     * @param nodeDetailViewModel   the view model of the node detail panel
     * @param conversationViewModel the view model of the conversation, reset if
     *                              its node is deleted
     */
    public DeleteNodePresenter(TopicViewModel topicViewModel, NodeDetailViewModel nodeDetailViewModel,
            ConversationViewModel conversationViewModel) {
        this.topicViewModel = topicViewModel;
        this.nodeDetailViewModel = nodeDetailViewModel;
        this.conversationViewModel = conversationViewModel;
    }

    @Override
    public void prepareSuccessView(DeleteNodeOutputData outputData) {
        Set<String> removedIds = Set.copyOf(outputData.removedNodeIds());
        if (topicViewModel.getState().topic() != null) {
            topicViewModel.setState(topicViewModel.getState().withoutNodes(removedIds));
        } else {
            topicViewModel.setState(topicViewModel.getState().withoutPendingDelete());
        }
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withoutNodes(removedIds));
        conversationViewModel.setState(conversationViewModel.getState().withoutNodes(removedIds));
    }

    @Override
    public void prepareFailView(String message) {
        topicViewModel.setState(topicViewModel.getState().withoutPendingDelete());
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError(message));
    }

    @Override
    public void prepareConfirmationView(String targetNodeId, List<DeleteConfirmationData> titlesToRemove) {
        topicViewModel.setState(topicViewModel.getState().withPendingDelete(targetNodeId, titlesToRemove));
    }
}
