package entity;

public record Edge(String fromNodeId, String toNodeId) {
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
