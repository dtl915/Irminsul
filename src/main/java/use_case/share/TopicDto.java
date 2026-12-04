package use_case.share;

import java.util.List;

import entity.Topic;

/**
 * A topic with its graph, for the outer layers.
 *
 * @param topicId    the id of the topic
 * @param rootNodeId the id of the root node
 * @param nodes      all nodes of the topic
 * @param edges      all edges of the topic
 */
public record TopicDto(String topicId, String rootNodeId, List<NodeDto> nodes, List<EdgeDto> edges) {
    /** Makes defensive copies of the node and edge lists. */
    public TopicDto {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
    }

    /**
     * Creates the DTO of a topic with all its nodes and edges.
     *
     * @param topic the topic
     * @return the DTO
     */
    public static TopicDto from(Topic topic) {
        List<NodeDto> nodes = topic.getNodes().stream().map(node -> NodeDto.from(node)).toList();
        List<EdgeDto> edges = topic.getEdges().stream().map(edge -> EdgeDto.from(edge)).toList();
        return new TopicDto(topic.getId(), topic.getRootNodeId(), nodes, edges);
    }

    /**
     * Finds a node of this topic by id.
     *
     * @param nodeId the id to look for
     * @return the node
     * @throws IllegalArgumentException if this topic has no such node
     */
    public NodeDto findNode(String nodeId) {
        for (NodeDto node : nodes) {
            if (node.nodeId().equals(nodeId)) {
                return node;
            }
        }
        throw new IllegalArgumentException("node id does not exist: " + nodeId);
    }
}
