package use_case.delete_node;

/**
 * Information about a node that would be removed by a deletion, shown for
 * User's confirmation.
 *
 * @param nodeId the node's id
 * @param title  the node's title
 */
public record DeleteConfirmationData(String nodeId, String title) {

}
