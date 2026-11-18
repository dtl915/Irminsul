package use_case.open_node;

import java.util.List;

import use_case.share.NodeDto;

public record OpenNodeOutputData(NodeDto node, List<NodeDto> prereqs, List<NodeDto> children) {

}
