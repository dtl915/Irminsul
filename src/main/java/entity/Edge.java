package entity;

/**
 * A directed link between two concepts: the first is a prerequisite of the second.
 *
 * @param fromNodeId the id of the prerequisite (parent) node
 * @param toNodeId   the id of the dependent (child) node
 * @throws IllegalArgumentException if an id is null or blank, or both ids are equal
 */
public record Edge(String fromNodeId, String toNodeId) {
    /** Checks that both ids are present and differ. */
    public Edge {
        if (fromNodeId == null || fromNodeId.isBlank()
                || toNodeId == null || toNodeId.isBlank()) {
            throw new IllegalArgumentException("Edge endpoints cannot be null or blank");
        }
        if (fromNodeId.equals(toNodeId)) {
            throw new IllegalArgumentException("Edge cannot connect a node to itself");
        }
    }
}
