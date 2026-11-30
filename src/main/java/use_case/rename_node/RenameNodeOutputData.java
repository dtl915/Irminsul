package use_case.rename_node;

import use_case.share.NodeDto;

/**
 * Output of use case UC-5, "Rename a Concept Node": the result of the rename.
 *
 * @param node the renamed node, as stored
 */
public record RenameNodeOutputData(NodeDto node) {

}
