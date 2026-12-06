package interface_adapter.regenerate_overview;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import use_case.regenerate_overview.RegenerateOverviewOutputBoundary;
import use_case.regenerate_overview.RegenerateOverviewOutputData;
import use_case.share.NodeDto;

/**
 * Presenter of use case UC-4: shows the new overview in the node detail panel
 * and in the graph's copy of the node; reports a missing LLM provider through
 * the notice.
 */
public class RegenerateOverviewPresenter implements RegenerateOverviewOutputBoundary {

    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailVm;
    /** The topic graph's view model. */
    private final TopicViewModel topicVm;
    /** The notice banner's view model. */
    private final NoticeViewModel noticeVm;

    /**
     * Creates the presenter.
     *
     * @param nodeDetailVm the view model of the node detail panel
     * @param topicVm      the view model of the graph
     * @param noticeVm     the shared view model of the notice, which reports a
     *                     missing LLM provider
     */
    public RegenerateOverviewPresenter(NodeDetailViewModel nodeDetailVm, TopicViewModel topicVm,
            NoticeViewModel noticeVm) {
        this.nodeDetailVm = nodeDetailVm;
        this.topicVm = topicVm;
        this.noticeVm = noticeVm;
    }

    /**
     * Shows the new overview wherever the node is displayed: the detail panel
     * (as the open node or a listed neighbour) and the graph. A view that does
     * not show the node is left unchanged.
     *
     * @param outputData the id of the node and its new overview
     */
    @Override
    public void prepareSuccessView(RegenerateOverviewOutputData outputData) {
        updateDetailPanel(outputData);
        updateGraph(outputData);
    }

    /**
     * Shows the error in the detail panel. The overview shown is left unchanged.
     *
     * @param message a user-readable description of what went wrong
     */
    @Override
    public void prepareFailView(String message) {
        NodeDetailViewState detailState = nodeDetailVm.getState();
        nodeDetailVm.setState(detailState.withError(message));
    }

    /** Tells the user through the notice that no LLM provider is set, offering the settings screen. */
    @Override
    public void prepareMissingSettingsView() {
        NoticeViewState notice = noticeVm.getState();
        noticeVm.setState(notice.withMissingSettings());
    }

    /**
     * Replaces the node's overview in the detail panel, if the panel shows it.
     *
     * @param outputData the id of the node and its new overview
     */
    private void updateDetailPanel(RegenerateOverviewOutputData outputData) {
        NodeDetailViewState detailState = nodeDetailVm.getState();
        List<NodeDto> shownNodes = nodesShownIn(detailState);
        Optional<NodeDto> shownNode = find(shownNodes, outputData.nodeId());
        if (shownNode.isEmpty()) {
            return;
        }

        NodeDto updated = withOverview(shownNode.get(), outputData.overview());
        nodeDetailVm.setState(detailState.withNode(updated));
    }

    /**
     * Replaces the node's overview in the graph, if a topic is displayed and
     * contains the node.
     *
     * @param outputData the id of the node and its new overview
     */
    private void updateGraph(RegenerateOverviewOutputData outputData) {
        TopicViewState graphState = topicVm.getState();
        if (graphState.topic() == null) {
            return;
        }
        Optional<NodeDto> graphNode = find(graphState.topic().nodes(), outputData.nodeId());
        if (graphNode.isEmpty()) {
            return;
        }

        NodeDto updated = withOverview(graphNode.get(), outputData.overview());
        topicVm.setState(graphState.withNode(updated));
    }

    /**
     * Lists every node the detail panel shows: its prerequisites, its children
     * and the open node.
     *
     * @param detailState the state of the detail panel
     * @return the nodes shown in the panel
     */
    private static List<NodeDto> nodesShownIn(NodeDetailViewState detailState) {
        List<NodeDto> shown = new ArrayList<>(detailState.openedPrereqs());
        shown.addAll(detailState.openedChildren());
        if (detailState.openedNode() != null) {
            shown.add(detailState.openedNode());
        }
        return shown;
    }

    /**
     * Finds a node by id.
     *
     * @param nodes  the nodes to search
     * @param nodeId the id of the node
     * @return the node, or empty if it is not in the list
     */
    private static Optional<NodeDto> find(List<NodeDto> nodes, String nodeId) {
        return nodes.stream()
                .filter(n -> n.nodeId().equals(nodeId))
                .findFirst();
    }

    /**
     * Copies a node with a different overview.
     *
     * @param node     the node to copy
     * @param overview the new overview, in markdown
     * @return the copy
     */
    private static NodeDto withOverview(NodeDto node, String overview) {
        return new NodeDto(node.nodeId(), node.title(), overview, node.state(), node.expanded());
    }
}
