package interface_adapter.regenerate_overview;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import use_case.regenerate_overview.RegenerateOverviewOutputBoundary;
import use_case.regenerate_overview.RegenerateOverviewOutputData;
import use_case.share.NodeDto;

/**
 * Presenter of use case UC-4: shows the new overview in the node panel and the
 * graph's copy of the node; opens the settings screen if no provider is set.
 */
public class RegenerateOverviewPresenter implements RegenerateOverviewOutputBoundary {

    private final NodeDetailViewModel nodeDetailVm;
    private final TopicViewModel topicVm;
    private final ViewManagerModel viewManager;

    public RegenerateOverviewPresenter(NodeDetailViewModel nodeDetailVm, TopicViewModel topicVm,
            ViewManagerModel viewManager) {
        this.nodeDetailVm = nodeDetailVm;
        this.topicVm = topicVm;
        this.viewManager = viewManager;
    }

    @Override
    public void prepareSuccessView(RegenerateOverviewOutputData outputData) {
        NodeDetailViewState detail = nodeDetailVm.getState();
        List<NodeDto> shown = new ArrayList<>(detail.openedPrereqs());
        shown.addAll(detail.openedChildren());
        if (detail.openedNode() != null) {
            shown.add(detail.openedNode());
        }
        find(shown, outputData.nodeId()).ifPresent(
                node -> nodeDetailVm.setState(detail.withNode(withOverview(node, outputData.overview()))));

        TopicViewState graph = topicVm.getState();
        if (graph.topic() != null) {
            find(graph.topic().nodes(), outputData.nodeId()).ifPresent(
                    node -> topicVm.setState(graph.withNode(withOverview(node, outputData.overview()))));
        }
    }

    @Override
    public void prepareFailView(String message) {
        nodeDetailVm.setState(nodeDetailVm.getState().withError(message));
    }

    @Override
    public void prepareMissingSettingsView() {
        viewManager.setState(ViewManagerModel.SETTINGS);
    }

    private static Optional<NodeDto> find(List<NodeDto> nodes, String nodeId) {
        return nodes.stream().filter(n -> n.nodeId().equals(nodeId)).findFirst();
    }

    private static NodeDto withOverview(NodeDto node, String overview) {
        return new NodeDto(node.nodeId(), node.title(), overview, node.state(), node.expanded());
    }
}
