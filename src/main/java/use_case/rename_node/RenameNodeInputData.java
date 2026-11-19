package use_case.rename_node;

/**
 * Input of use case UC-5, "Rename a Concept Node": what is needed when it renames a node.
 *
 * @param nodeId the id of the node to rename
 * @param newTitle the new title
 */
public record RenameNodeInputData(String nodeId, String newTitle) {

}
