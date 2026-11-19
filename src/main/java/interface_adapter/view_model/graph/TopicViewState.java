package interface_adapter.view_model.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import use_case.delete_node.DeleteConfirmationData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

public record TopicViewState(

        TopicDto topic,
        String selectedNodeId,
        String errorMessage,
        DeleteConfirmationData pendingDelete) {

    public static TopicViewState empty() {
        return new TopicViewState(null, null, null, null);
    }

    public TopicViewState withError(String message) {
        return new TopicViewState(topic, selectedNodeId, message, pendingDelete);
    }

    /**
     * Replaces the whole graph (create, load); clears selection, error and warning.
     */
    public TopicViewState withTopic(TopicDto newTopic) {
        return new TopicViewState(newTopic, null, null, null);
    }

    public TopicViewState withNewNodes(List<NodeDto> nodes, List<EdgeDto> edges) {
        List<NodeDto> newNodes = new ArrayList<>(topic.nodes());
        List<EdgeDto> newEdges = new ArrayList<>(topic.edges());

        newNodes.addAll(nodes);
        newEdges.addAll(edges);

        TopicDto newTopic = new TopicDto(topic.rootNodeId(), List.copyOf(newNodes), List.copyOf(newEdges));
        return new TopicViewState(newTopic, selectedNodeId, null, null);
    }

    public TopicViewState withNode(NodeDto updated) {
        List<NodeDto> nodes = topic.nodes().stream()
                .map(n -> n.nodeId().equals(updated.nodeId()) ? updated : n)
                .toList();
        TopicDto newTopic = new TopicDto(topic.rootNodeId(), nodes, topic.edges());
        return new TopicViewState(newTopic, selectedNodeId, null, pendingDelete);
    }

    /** Removes nodes and every edge touching them (delete). */
    public TopicViewState withoutNodes(Set<String> removedIds) {
        List<NodeDto> nodes = topic.nodes().stream()
                .filter(n -> !removedIds.contains(n.nodeId()))
                .toList();
        List<EdgeDto> edges = topic.edges().stream()
                .filter(e -> !removedIds.contains(e.fromNodeId())
                        && !removedIds.contains(e.toNodeId()))
                .toList();
        String selection = (selectedNodeId != null && removedIds.contains(selectedNodeId)) ? null : selectedNodeId;
        TopicDto newTopic = new TopicDto(topic.rootNodeId(), nodes, edges);
        return new TopicViewState(newTopic, selection, null, null);
    }

    public TopicViewState withPendingDelete(DeleteConfirmationData data) {
        return new TopicViewState(topic, selectedNodeId, null, data);
    }

    public TopicViewState withSelection(String selectedNodeId) {
        return new TopicViewState(topic, selectedNodeId, null, null);
    }
}
