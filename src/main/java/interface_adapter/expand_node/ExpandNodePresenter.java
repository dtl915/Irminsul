package interface_adapter.expand_node;

import java.util.ArrayList;
import java.util.List;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import use_case.expand_node.ExpandNodeOutputBoundary;
import use_case.expand_node.ExpandNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/**
 * Presenter of use case UC-2: adds the new nodes and edges to the graph,
 * replaces the expanded node and selects it, and loads the node with all its
 * prerequisites and children into the node detail panel. The screen stays
 * on the graph: the node expands in place (GUI decision E15), and the detail
 * page opens on the next click (UC-3). Errors are shown on the graph; the
 * settings screen opens if no provider is set.
 */
public class ExpandNodePresenter implements ExpandNodeOutputBoundary {

    private final TopicViewModel topicVm;
    private final NodeDetailViewModel nodeDetailVm;
    private final ViewManagerModel viewManager;

    /**
     * Creates the presenter.
     *
     * @param topicVm      the view model of the graph
     * @param nodeDetailVm the view model of the node detail panel
     * @param viewManager  switches between screens
     */
    public ExpandNodePresenter(TopicViewModel topicVm, NodeDetailViewModel nodeDetailVm,
            ViewManagerModel viewManager) {
        this.topicVm = topicVm;
        this.nodeDetailVm = nodeDetailVm;
        this.viewManager = viewManager;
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
        NodeDto node = outputData.node();

        TopicViewState graph = topicVm.getState();
        TopicViewState withNewNodes = graph.withNewNodes(outputData.newNodes(), outputData.newEdges());
        TopicViewState withNode = withNewNodes.withNode(node);
        TopicViewState selected = withNode.withSelection(node.nodeId());
        topicVm.setState(selected);

        TopicDto topic = selected.topic();
        openNode(topic, node);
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

    /** Opens the settings screen so the user can set up an LLM provider. */
    @Override
    public void prepareMissingSettingsView() {
        viewManager.setState(ViewManagerModel.SETTINGS);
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
                NodeDto prereq = findNode(topic, parentId);
                prereqs.add(prereq);
            }
            if (parentId.equals(nodeId)) {
                NodeDto child = findNode(topic, childId);
                children.add(child);
            }
        }

        NodeDetailViewState detail = nodeDetailVm.getState();
        nodeDetailVm.setState(detail.withNewOpenedNode(node, prereqs, children));
    }

    /**
     * Finds a node of the topic by id.
     *
     * @param topic  the topic
     * @param nodeId the id to look for
     * @return the node
     * @throws IllegalArgumentException if the topic has no such node
     */
    private static NodeDto findNode(TopicDto topic, String nodeId) {
        for (NodeDto node : topic.nodes()) {
            if (node.nodeId().equals(nodeId)) {
                return node;
            }
        }
        throw new IllegalArgumentException("node id does not exist: " + nodeId);
    }
}
