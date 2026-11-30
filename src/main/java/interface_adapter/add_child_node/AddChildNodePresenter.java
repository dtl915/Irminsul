package interface_adapter.add_child_node;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.add_child_node.AddChildNodeOutputBoundary;
import use_case.add_child_node.AddChildNodeOutputData;

public class AddChildNodePresenter implements AddChildNodeOutputBoundary {

    private final TopicViewModel topicViewModel;
    private final NodeDetailViewModel nodeDetailViewModel;

    public AddChildNodePresenter(TopicViewModel topicViewModel, NodeDetailViewModel nodeDetailViewModel) {
        this.topicViewModel = topicViewModel;
        this.nodeDetailViewModel = nodeDetailViewModel;
    }

    @Override
    public void prepareSuccessView(AddChildNodeOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
