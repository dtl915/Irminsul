package interface_adapter.view_model.node_detail;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import use_case.share.NodeDto;

/**
 * What the node detail panel shows.
 *
 * @param openedNode     the node to be displayed, or null if none is open
 * @param openedPrereqs  the open node's prerequisite nodes
 * @param openedChildren the open node's child nodes
 * @param errorMessage   the error to show, or null if there is none
 */
public record NodeDetailViewState(NodeDto openedNode, List<NodeDto> openedPrereqs, List<NodeDto> openedChildren,
        String errorMessage) {

    /**
     * Returns the state with no node open and no error.
     *
     * @return the empty state
     */
    public static NodeDetailViewState empty() {
        return new NodeDetailViewState(null, List.of(), List.of(), null);
    }

    /**
     * Returns this state with an error.
     *
     * @param message the error to show
     * @return the new state
     */
    public NodeDetailViewState withError(String message) {
        return new NodeDetailViewState(openedNode, openedPrereqs, openedChildren, message);
    }

    /**
     * Replaces a node wherever it appears: the open node, or a listed neighbour.
     *
     * @param updated the node's new version
     * @return the new state
     */
    public NodeDetailViewState withNode(NodeDto updated) {
        NodeDto main = (openedNode != null && openedNode.nodeId().equals(updated.nodeId())) ? updated : openedNode;
        List<NodeDto> newPrereqs = openedPrereqs.stream()
                .map(n -> n.nodeId().equals(updated.nodeId()) ? updated : n)
                .toList();
        List<NodeDto> newChildren = openedChildren.stream()
                .map(n -> n.nodeId().equals(updated.nodeId()) ? updated : n)
                .toList();
        return new NodeDetailViewState(main, newPrereqs, newChildren, null);
    }

    /**
     * Appends child nodes to the open node's child nodes.
     *
     * @param childs the child nodes to add
     * @return the new state
     */
    public NodeDetailViewState withAddedChildren(List<NodeDto> childs) {
        List<NodeDto> newChildren = new ArrayList<>(openedChildren);

        newChildren.addAll(childs);
        return new NodeDetailViewState(openedNode, openedPrereqs, List.copyOf(newChildren), null);

    }

    /**
     * Appends prerequisite nodes to the open node's prerequisite nodes.
     *
     * @param prereqs the prerequisite nodes to add
     * @return the new state
     */
    public NodeDetailViewState withAddedPrereqs(List<NodeDto> prereqs) {
        List<NodeDto> newPrereqs = new ArrayList<>(this.openedPrereqs);

        newPrereqs.addAll(prereqs);
        return new NodeDetailViewState(openedNode, List.copyOf(newPrereqs), openedChildren, null);
    }

    /**
     * Opens a different node, replacing the previous one and its neighbours.
     *
     * @param node     the node to open
     * @param prereqs  its prerequisite nodes
     * @param children its child nodes
     * @return the new state
     */
    public NodeDetailViewState withNewOpenedNode(NodeDto node, List<NodeDto> prereqs, List<NodeDto> children) {
        return new NodeDetailViewState(node, List.copyOf(prereqs), List.copyOf(children), null);
    }

    /**
     * Clears the panel if the open node was removed; otherwise drops the removed
     * nodes from the prerequisite and child nodes.
     *
     * @param removedIds the ids of the removed nodes
     * @return the new state
     */
    public NodeDetailViewState withoutNodes(Set<String> removedIds) {
        if (openedNode == null || removedIds.contains(openedNode.nodeId())) {
            return empty();
        }
        List<NodeDto> newPrereqs = openedPrereqs.stream()
                .filter(n -> !removedIds.contains(n.nodeId()))
                .toList();
        List<NodeDto> newChildren = openedChildren.stream()
                .filter(n -> !removedIds.contains(n.nodeId()))
                .toList();
        return new NodeDetailViewState(openedNode, newPrereqs, newChildren, null);
    }

}
