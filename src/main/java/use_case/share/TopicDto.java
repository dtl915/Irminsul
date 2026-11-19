package use_case.share;

import java.util.List;

public record TopicDto(String rootNodeId, List<NodeDto> nodes, List<EdgeDto> edges) {
    public TopicDto {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
    }
}