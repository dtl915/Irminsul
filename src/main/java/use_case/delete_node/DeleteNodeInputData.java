package use_case.delete_node;

/**
 * Input of use case UC-7, "Delete a Concept Node": what is needed when it deletes a node.
 *
 * @param nodeId the id of the node to delete
 * @param confirmed whether the user has already confirmed the deletion
 */
public record DeleteNodeInputData(String nodeId, boolean confirmed) {

}
