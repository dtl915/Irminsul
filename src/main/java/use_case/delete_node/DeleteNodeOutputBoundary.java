package use_case.delete_node;

import java.util.List;

/**
 * Output boundary of use case UC-7, "Delete a Concept Node", implemented by the
 * presenter.
 * The use case deletes a node and its descendants from the current topic, after
 * the user has confirmed.
 */
public interface DeleteNodeOutputBoundary {

    /**
     * Presents the result when the deletion has been carried out.
     *
     * @param outputData the ids of all removed nodes
     */
    void prepareSuccessView(DeleteNodeOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);

    /**
     * Present the nodes that will be deleted for the user to confirm.
     *
     * @param targetNodeId  the node the user asked to delete
     * @param nodesToRemove the nodes that would be removed
     */
    void prepareConfirmationView(String targetNodeId, List<DeleteConfirmationData> nodesToRemove);
}
