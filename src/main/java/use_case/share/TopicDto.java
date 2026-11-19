package use_case.share;

import java.util.List;

/**
 * A topic with its graph, for the outer layers.
 *
 * @param rootNodeId the id of the root node
 * @param nodes      all nodes of the topic
 * @param edges      all edges of the topic
 */
public record TopicDto(String rootNodeId, List<NodeDto> nodes, List<EdgeDto> edges) {
    /** Makes defensive copies of the node and edge lists. */
    public TopicDto {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
    }
}