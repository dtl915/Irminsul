package interface_adapter.delete_node;

import java.util.*;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeOutputBoundary;
import use_case.delete_node.DeleteNodeOutputData;

public class DeleteNodePresenter implements DeleteNodeOutputBoundary {

    private final TopicViewModel topicViewModel;
    private final NodeDetailViewModel nodeDetailViewModel;

    public DeleteNodePresenter (TopicViewModel topicViewModel, NodeDetailViewModel nodeDetailViewModel) {
        this.topicViewModel = topicViewModel;
        this.nodeDetailViewModel = nodeDetailViewModel;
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
