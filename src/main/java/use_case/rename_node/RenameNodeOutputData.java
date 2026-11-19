package use_case.rename_node;

/**
 * Output of use case UC-5, "Rename a Concept Node": the result of the rename.
 *
 * @param nodeId the id of the renamed node
 * @param newTitle its new title
 */
public record RenameNodeOutputData(String nodeId, String newTitle) {

}
