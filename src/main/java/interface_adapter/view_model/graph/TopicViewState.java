package interface_adapter.view_model.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import use_case.delete_node.DeleteConfirmationData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/**
 * What the graph screen shows.
 *
 * @param topic          the displayed topic, or null if none is open
 * @param selectedNodeId the id of the selected node, or null if none is
 *                       selected
 * @param errorMessage   the error to show, or null if there is none
 * @param pendingDelete  the data of nodes to be deleted, awaiting the user's
 *                       confirmation, or null
 */
public record TopicViewState(

        TopicDto topic,
        String selectedNodeId,
        String errorMessage,
        DeleteConfirmationData pendingDelete) {

    /**
     * Returns the state with no topic, selection, error or pending deletion.
     *
     * @return the empty state
     */
    public static TopicViewState empty() {
        return new TopicViewState(null, null, null, null);
    }

    /**
     * Returns this state with an error.
     *
     * @param message the error to show
     * @return the new state
     */
    public TopicViewState withError(String message) {
        return new TopicViewState(topic, selectedNodeId, message, pendingDelete);
    }

    /**
     * Replaces the whole graph (create, load); clears selection, error and pending
     * deletion.
     *
     * @param newTopic the topic to display
     * @return the new state
     */
    public TopicViewState withTopic(TopicDto newTopic) {
        return new TopicViewState(newTopic, null, null, null);
    }

    /**
     * Adds nodes and edges to the displayed topic.
     *
     * @param nodes the nodes to add
     * @param edges the edges to add
     * @return the new state
     */
    public TopicViewState withNewNodes(List<NodeDto> nodes, List<EdgeDto> edges) {
        List<NodeDto> newNodes = new ArrayList<>(topic.nodes());
        List<EdgeDto> newEdges = new ArrayList<>(topic.edges());

        newNodes.addAll(nodes);
        newEdges.addAll(edges);

        TopicDto newTopic = new TopicDto(topic.rootNodeId(), List.copyOf(newNodes), List.copyOf(newEdges));
        return new TopicViewState(newTopic, selectedNodeId, null, null);
    }

    /**
     * Replaces the node with the same id as the given one.
     *
     * @param updated the node's new version
     * @return the new state
     */
    public TopicViewState withNode(NodeDto updated) {
        List<NodeDto> nodes = topic.nodes().stream()
                .map(n -> n.nodeId().equals(updated.nodeId()) ? updated : n)
                .toList();
        TopicDto newTopic = new TopicDto(topic.rootNodeId(), nodes, topic.edges());
        return new TopicViewState(newTopic, selectedNodeId, null, pendingDelete);
    }

    /**
     * Removes nodes and every edge touching them (delete), and the selection if it
     * was removed.
     *
     * @param removedIds the ids of the removed nodes
     * @return the new state
     */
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

    /**
     * Returns this state waiting for the user to confirm a deletion.
     *
     * @param data the deletion to confirm
     * @return the new state
     */
    public TopicViewState withPendingDelete(DeleteConfirmationData data) {
        return new TopicViewState(topic, selectedNodeId, null, data);
    }

    /**
     * Returns this state with a node selected.
     *
     * @param selectedNodeId the id of the node being selected
     * @return the new state
     */
    public TopicViewState withSelection(String selectedNodeId) {
        return new TopicViewState(topic, selectedNodeId, null, null);
    }
}
