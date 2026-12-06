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
 * @param topic                 the displayed topic, or null if none is open
 * @param selectedNodeId        the id of the selected node, or null if none is
 *                              selected
 * @param errorMessage          the error to show, or null if there is none
 * @param pendingDelete         the data of nodes to be deleted, awaiting the
 *                              user's
 *                              confirmation, or empty if none
 * @param pendingDeleteTargetId the id of the node the user asked to delete,
 *                              or null if no deletion is pending
 * @param saveWarning           why the graph shown isn't saved, or null if
 *                              there is nothing to warn about; unlike an
 *                              error, the change it is about did happen
 */
public record TopicViewState(

        TopicDto topic,
        String selectedNodeId,
        String errorMessage,
        List<DeleteConfirmationData> pendingDelete,
        String pendingDeleteTargetId,
        String saveWarning) {

    /**
     * Returns the state with no topic, selection, error or pending deletion.
     *
     * @return the empty state
     */
    public static TopicViewState empty() {
        return new TopicViewState(null, null, null, List.of(), null, null);
    }

    /**
     * Returns this state with an error.
     *
     * @param message the error to show
     * @return the new state
     */
    public TopicViewState withError(String message) {
        return new TopicViewState(topic, selectedNodeId, message, pendingDelete, pendingDeleteTargetId, null);
    }

    /**
     * Replaces the whole graph (create, load); clears selection, error and pending
     * deletion.
     *
     * @param newTopic the topic to display
     * @return the new state
     */
    public TopicViewState withTopic(TopicDto newTopic) {
        return new TopicViewState(newTopic, null, null, List.of(), null, null);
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

        TopicDto newTopic = new TopicDto(topic.topicId(), topic.rootNodeId(), List.copyOf(newNodes),
                List.copyOf(newEdges));
        return new TopicViewState(newTopic, selectedNodeId, null, List.of(), null, null);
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
        TopicDto newTopic = new TopicDto(topic.topicId(), topic.rootNodeId(), nodes, topic.edges());
        return new TopicViewState(newTopic, selectedNodeId, null, pendingDelete, pendingDeleteTargetId, null);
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
        TopicDto newTopic = new TopicDto(topic.topicId(), topic.rootNodeId(), nodes, edges);
        return new TopicViewState(newTopic, selection, null, List.of(), null, null);
    }

    /**
     * Returns this state waiting for the user to confirm a deletion.
     *
     * @param targetId the id of the node the user asked to delete
     * @param data     the deletion to confirm
     * @return the new state
     */
    public TopicViewState withPendingDelete(String targetId, List<DeleteConfirmationData> data) {
        return new TopicViewState(topic, selectedNodeId, null, List.copyOf(data), targetId, null);
    }

    /**
     * Returns this state with no deletion waiting for confirmation
     * (the user cancelled, or the deletion failed).
     *
     * @return the new state
     */
    public TopicViewState withoutPendingDelete() {
        return new TopicViewState(topic, selectedNodeId, errorMessage, List.of(), null, saveWarning);
    }

    /**
     * Returns this state with a node selected.
     *
     * @param nodeId the id of the node being selected
     * @return the new state
     */
    public TopicViewState withSelection(String nodeId) {
        return new TopicViewState(topic, nodeId, null, List.of(), null, null);
    }

    /**
     * Returns this state with a save warning: the change shown worked but
     * couldn't be saved (UC-12 3a).
     *
     * @param message why the change isn't saved, or null for no warning
     * @return the new state
     */
    public TopicViewState withSaveWarning(String message) {
        return new TopicViewState(topic, selectedNodeId, errorMessage, pendingDelete, pendingDeleteTargetId, message);
    }

    /**
     * Whether a deletion is waiting for the user's confirmation.
     *
     * @return true if the confirmation dialog should be shown
     */
    public boolean hasPendingDelete() {
        return pendingDeleteTargetId != null;
    }
}
