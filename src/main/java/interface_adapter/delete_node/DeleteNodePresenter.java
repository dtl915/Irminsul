package interface_adapter.delete_node;

import java.util.List;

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
        j
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareConfirmationView(String targetNodeId, List<DeleteConfirmationData> titlesToRemove) {
    }
}
