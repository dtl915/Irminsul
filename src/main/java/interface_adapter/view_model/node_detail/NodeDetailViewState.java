package interface_adapter.view_model.node_detail;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import use_case.share.NodeDto;

public record NodeDetailViewState(NodeDto openedNode, List<NodeDto> openedPrereqs, List<NodeDto> openedChildren,
        String errorMessage) {

    public static NodeDetailViewState empty() {
        return new NodeDetailViewState(null, List.of(), List.of(), null);
    }

    public NodeDetailViewState withError(String message) {
        return new NodeDetailViewState(openedNode, openedPrereqs, openedChildren, message);
    }

    /**
     * Replaces a node wherever it appears: the open node, or a listed neighbour.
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

    public NodeDetailViewState withAddedChildren(List<NodeDto> childs) {
        List<NodeDto> newChildren = new ArrayList<>(openedChildren);

        newChildren.addAll(childs);
        return new NodeDetailViewState(openedNode, openedPrereqs, List.copyOf(newChildren), null);

    }

    public NodeDetailViewState withAddedPrereqs(List<NodeDto> prereqs) {
        List<NodeDto> newPrereqs = new ArrayList<>(this.openedPrereqs);

        newPrereqs.addAll(prereqs);
        return new NodeDetailViewState(openedNode, List.copyOf(newPrereqs), openedChildren, null);
    }

    public NodeDetailViewState withNewOpenedNode(NodeDto node, List<NodeDto> prereqs, List<NodeDto> children) {
        return new NodeDetailViewState(node, List.copyOf(prereqs), List.copyOf(children), null);
    }

    /**
     * Clears the panel if the open node was removed; otherwise drops removed
     * neighbours.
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
