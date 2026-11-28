package interface_adapter.open_node;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import use_case.open_node.OpenNodeOutputBoundary;
import use_case.open_node.OpenNodeOutputData;
import use_case.share.NodeDto;

/**
 * Presenter of use case UC-3: shows the opened node in the detail panel and
 * updates its progress state in the graph. Selection and a pending delete
 * confirmation in the graph are left as they are.
 */
public class OpenNodePresenter implements OpenNodeOutputBoundary {

    private final NodeDetailViewModel nodeDetailVm;
    private final TopicViewModel topicVm;

    public OpenNodePresenter(NodeDetailViewModel nodeDetailVm, TopicViewModel topicVm) {
        this.nodeDetailVm = nodeDetailVm;
        this.topicVm = topicVm;
    }

    @Override
    public void prepareSuccessView(OpenNodeOutputData outputData) {
        NodeDto node = outputData.node();

        NodeDetailViewState detailState = nodeDetailVm.getState();
        NodeDetailViewState openedState =
                detailState.withNewOpenedNode(node, outputData.prereqs(), outputData.children());
        nodeDetailVm.setState(openedState);

        TopicViewState graphState = topicVm.getState();
        topicVm.setState(graphState.withNode(node));
    }

    @Override
    public void prepareFailView(String message) {
        NodeDetailViewState detailState = nodeDetailVm.getState();
        nodeDetailVm.setState(detailState.withError(message));
    }
}
