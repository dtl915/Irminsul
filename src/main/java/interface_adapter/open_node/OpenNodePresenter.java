package interface_adapter.open_node;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.open_node.OpenNodeOutputBoundary;
import use_case.open_node.OpenNodeOutputData;

/** Presenter of use case UC-3: shows the opened node and selects it in the graph. */
public class OpenNodePresenter implements OpenNodeOutputBoundary {

    private final NodeDetailViewModel nodeDetailVm;
    private final TopicViewModel topicVm;

    public OpenNodePresenter(NodeDetailViewModel nodeDetailVm, TopicViewModel topicVm) {
        this.nodeDetailVm = nodeDetailVm;
        this.topicVm = topicVm;
    }

    @Override
    public void prepareSuccessView(OpenNodeOutputData outputData) {
        nodeDetailVm.setState(nodeDetailVm.getState()
                .withNewOpenedNode(outputData.node(), outputData.prereqs(), outputData.children()));
        topicVm.setState(topicVm.getState()
                .withNode(outputData.node())
                .withSelection(outputData.node().nodeId()));
    }

    @Override
    public void prepareFailView(String message) {
        nodeDetailVm.setState(nodeDetailVm.getState().withError(message));
    }
}
