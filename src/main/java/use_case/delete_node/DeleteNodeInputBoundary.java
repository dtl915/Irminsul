package use_case.delete_node;

/**
 * Input boundary of use case UC-7, "Delete a Concept Node", called by the
 * controller.
 * The use case deletes a node and its descendants from the current topic, after
 * the user has confirmed.
 */
public interface DeleteNodeInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node to delete and whether the user has confirmed the
     *                  deletion
     */
    void execute(DeleteNodeInputData inputData);
}
