package interface_adapter.add_child_node;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import use_case.add_child_node.AddChildNodeOutputBoundary;
import use_case.add_child_node.AddChildNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;

import java.util.List;

public final class AddChildNodePresenter implements AddChildNodeOutputBoundary {

    /** The topic graph's view model. */
    private final TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailViewModel;

    /**
     * Creates the presenter.
     *
     * @param topicViewModel      the graph's view model, which gets the new node and edge
     * @param nodeDetailViewModel the node detail's view model, which gets the new child
     *                            and any error
     */
    public AddChildNodePresenter(TopicViewModel topicViewModel, NodeDetailViewModel nodeDetailViewModel) {
        this.topicViewModel = topicViewModel;
        this.nodeDetailViewModel = nodeDetailViewModel;
    }

    @Override
    public void prepareSuccessView(AddChildNodeOutputData outputData) {
        NodeDto childNode = outputData.newNode();
        String parentId = outputData.newEdge().fromNodeId();
        String childId = outputData.newEdge().toNodeId();
        EdgeDto edge = new EdgeDto(parentId, childId);

        if (topicViewModel.getState().topic() != null) {
            topicViewModel.setState(topicViewModel.getState().withNewNodes(List.of(childNode), List.of(edge)));
        }

        NodeDetailViewState detail = nodeDetailViewModel.getState();
        if (detail.openedNode() != null && detail.openedNode().nodeId().equals(parentId)) {
            nodeDetailViewModel.setState(detail.withAddedChildren(List.of(childNode)));
        }
    }

    @Override
    public void prepareFailView(String message) {
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError(message));
    }
}
