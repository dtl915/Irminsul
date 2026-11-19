package use_case.share;

/**
 * An edge of the graph, for the outer layers.
 *
 * @param fromNodeId the id of the node the edge starts at
 * @param toNodeId   the id of the node the edge points to
 */
public record EdgeDto(String fromNodeId, String toNodeId) {

}
