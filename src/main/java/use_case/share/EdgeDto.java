package use_case.share;

import entity.Edge;

/**
 * An edge of the graph, for the outer layers.
 *
 * @param fromNodeId the id of the node the edge starts at
 * @param toNodeId   the id of the node the edge points to
 */
public record EdgeDto(String fromNodeId, String toNodeId) {
    /**
     * Creates the DTO of an edge.
     *
     * @param edge the edge
     * @return the DTO
     */
    public static EdgeDto from(Edge edge) {
        return new EdgeDto(edge.fromNodeId(), edge.toNodeId());
    }
}
