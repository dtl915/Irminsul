package use_case.delete_node;

import java.util.List;

/**
 * Output of use case UC-7, "Delete a Concept Node": the result of the deletion.
 *
 * @param removedNodeIds the ids of the removed nodes
 */
public record DeleteNodeOutputData(List<String> removedNodeIds) {

}
