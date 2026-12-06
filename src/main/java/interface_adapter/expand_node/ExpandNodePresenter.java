package interface_adapter.expand_node;

import java.util.ArrayList;
import java.util.List;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import use_case.expand_node.ExpandNodeOutputBoundary;
import use_case.expand_node.ExpandNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/**
 * Presenter of use case UC-2: adds the new nodes and edges to the graph,
 * replaces the expanded node and selects it, and loads the node with all its
 * prerequisites and children into the node detail panel. The node expands
 * in place (GUI decision E15), and the detail page opens on the next click
 * (UC-3). Errors are shown on the graph; a missing LLM provider is reported
 * through the notice.
 */
public class ExpandNodePresenter implements ExpandNodeOutputBoundary {

    /** The topic graph's view model. */
    private final TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailVm;
    /** The notice banner's view model. */
    private final NoticeViewModel noticeVm;

    /**
     * Creates the presenter.
     *
     * @param topicVm      the view model of the graph
     * @param nodeDetailVm the view model of the node detail panel
     * @param noticeVm     the shared view model of the notice, which reports a
     *                     missing LLM provider
     */
    public ExpandNodePresenter(TopicViewModel topicVm, NodeDetailViewModel nodeDetailVm,
            NoticeViewModel noticeVm) {
        this.topicVm = topicVm;
        this.nodeDetailVm = nodeDetailVm;
        this.noticeVm = noticeVm;
    }

    /**
     * Shows the expansion: the graph gains the new nodes and edges, the
     * expanded node is replaced and selected, and the node detail panel holds
     * the node with all its prerequisites and children.
     *
     * @param outputData the expanded node, the new nodes and the new edges
     */
    @Override
    public void prepareSuccessView(ExpandNodeOutputData outputData) {
        showExpansion(outputData, null);
    }

    /**
     * Shows the expansion as {@link #prepareSuccessView} does, with a save
     * warning on the graph instead of an error: the expansion itself worked,
     * so the graph is not reported as unchanged and nothing is retried.
     *
     * @param outputData the expanded node, the new nodes and the new edges
     * @param message    a user-readable description of the save failure
     */
    @Override
    public void prepareSaveFailedView(ExpandNodeOutputData outputData, String message) {
        showExpansion(outputData, message);
    }

    /**
     * Shows the error on the graph, which is left unchanged.
     *
     * @param message a user-readable description of what went wrong
     */
    @Override
    public void prepareFailView(String message) {
        TopicViewState graph = topicVm.getState();
        topicVm.setState(graph.withError(message));
    }

    /** Tells the user through the notice that no LLM provider is set, offering the settings screen. */
    @Override
    public void prepareMissingSettingsView() {
        NoticeViewState notice = noticeVm.getState();
        noticeVm.setState(notice.withMissingSettings());
    }

    /**
     * Adds the new nodes and edges to the graph, replaces and selects the
     * expanded node, and opens it in the node detail panel. The graph changes
     * once, with its save warning (or none) already set.
     *
     * @param outputData  the expanded node, the new nodes and the new edges
     * @param saveWarning why the expansion isn't saved, or null if it is
     */
    private void showExpansion(ExpandNodeOutputData outputData, String saveWarning) {
        NodeDto node = outputData.node();

        TopicViewState graph = topicVm.getState();
        TopicViewState withNewNodes = graph.withNewNodes(outputData.newNodes(), outputData.newEdges());
        TopicViewState withNode = withNewNodes.withNode(node);
        TopicViewState selected = withNode.withSelection(node.nodeId());
        TopicViewState shown = selected.withSaveWarning(saveWarning);
        topicVm.setState(shown);

        TopicDto topic = shown.topic();
        openNode(topic, node);
    }

    /**
     * Loads the node into the node detail panel with every prerequisite and
     * child it now has in the graph, not only the new ones (a node can
     * already have a parent, or children added by hand before it was
     * expanded).
     *
     * @param topic the displayed topic, already updated
     * @param node  the expanded node
     */
    private void openNode(TopicDto topic, NodeDto node) {
        String nodeId = node.nodeId();
        List<NodeDto> prereqs = new ArrayList<>();
        List<NodeDto> children = new ArrayList<>();

        for (EdgeDto edge : topic.edges()) {
            String parentId = edge.fromNodeId();
            String childId = edge.toNodeId();
            if (childId.equals(nodeId)) {
                NodeDto prereq = topic.findNode(parentId);
                prereqs.add(prereq);
            }
            if (parentId.equals(nodeId)) {
                NodeDto child = topic.findNode(childId);
                children.add(child);
            }
        }

        NodeDetailViewState detail = nodeDetailVm.getState();
        nodeDetailVm.setState(detail.withNewOpenedNode(node, prereqs, children));
    }
}
