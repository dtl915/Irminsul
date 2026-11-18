package use_case.expand_node;

import java.util.List;

import use_case.share.EdgeDto;
import use_case.share.NodeDto;

public record ExpandNodeOutputData(NodeDto node, List<NodeDto> newNodes, List<EdgeDto> newEdges) {

}
