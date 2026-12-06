package interface_adapter.toggle_mastery;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import use_case.toggle_mastery.ToggleMasteryOutputBoundary;
import use_case.toggle_mastery.ToggleMasteryOutputData;

/**
 * Presenter of use case UC-8, "Toggle Mastery of a Concept Node": shows the node's new
 * mastery state on the graph and in the node detail panel, or shows the error.
 */
public class ToggleMasteryPresenter implements ToggleMasteryOutputBoundary {

    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailVm;
    /** The topic graph's view model. */
    private final TopicViewModel topicVm;

    /**
     * Creates the presenter.
     *
     * @param nodeDetailVm the node detail panel's view model
     * @param topicVm      the graph screen's view model
     */
    public ToggleMasteryPresenter(NodeDetailViewModel nodeDetailVm, TopicViewModel topicVm) {
        this.nodeDetailVm = nodeDetailVm;
        this.topicVm = topicVm;
    }

    /**
     * Replaces the node with its new mastery state on the graph and, wherever it is shown,
     * in the detail panel (as the open node or as a listed neighbour).
     *
     * @param outputData the id of the node and its new mastery state
     */
    @Override
    public void prepareSuccessView(ToggleMasteryOutputData outputData) {
        TopicDto topic = topicVm.getState().topic();
        NodeDto oldNode = topic.nodes().stream()
                .filter((node) -> node.nodeId().equals(outputData.nodeId()))
                .findFirst()
                .orElseThrow();

        NodeDto updatedNode = new NodeDto(oldNode.nodeId(), oldNode.title(), oldNode.overview(),
                outputData.newState(), oldNode.expanded());

        nodeDetailVm.setState(nodeDetailVm.getState().withNode(updatedNode));
        topicVm.setState(topicVm.getState().withNode(updatedNode));
    }

    /**
     * Shows the error on the graph screen.
     *
     * @param message a user-readable description of what went wrong
     */
    @Override
    public void prepareFailView(String message) {
        topicVm.setState(topicVm.getState().withError(message));
    }
}
