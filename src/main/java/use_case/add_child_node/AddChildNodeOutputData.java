package use_case.add_child_node;

import use_case.share.EdgeDto;
import use_case.share.NodeDto;

public record AddChildNodeOutputData(NodeDto newNode, EdgeDto newEdge) {

}
