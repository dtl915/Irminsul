package interface_adapter.rename_node;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.rename_node.RenameNodeOutputBoundary;
import use_case.rename_node.RenameNodeOutputData;
import use_case.share.NodeDto;

/**
 * Presenter of use case UC-5, "Rename a Concept Node".
 * Shows the renamed node on the graph and in the node detail panel, or shows
 * the error.
 */
public final class RenameNodePresenter implements RenameNodeOutputBoundary {

    /** The topic graph's view model. */
    private final TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailViewModel;

    /**
     * Creates the presenter.
     *
     * @param topicViewModel      the graph's view model, which gets the new title
     * @param nodeDetailViewModel the node detail's view model, which gets the new title
     *                            and any error
     */
    public RenameNodePresenter(TopicViewModel topicViewModel, NodeDetailViewModel nodeDetailViewModel) {
        this.topicViewModel = topicViewModel;
        this.nodeDetailViewModel = nodeDetailViewModel;
    }

    @Override
    public void prepareSuccessView(RenameNodeOutputData outputData) {
        NodeDto renamed = outputData.node();

        if (topicViewModel.getState().topic() != null) {
            topicViewModel.setState(topicViewModel.getState().withNode(renamed));
        }

        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withNode(renamed));
    }

    @Override
    public void prepareFailView(String message) {
        nodeDetailViewModel.setState(nodeDetailViewModel.getState().withError(message));
    }
}
