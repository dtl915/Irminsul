package use_case.open_node;

import java.util.List;

import use_case.share.NodeDto;

/**
 * Output of use case UC-3, "Open an Expanded Concept Node (View &amp; Mark Visited)": the result of the opened node.
 *
 * @param node the opened node
 * @param prereqs its prerequisite nodes
 * @param children its child nodes
 */
public record OpenNodeOutputData(NodeDto node, List<NodeDto> prereqs, List<NodeDto> children) {

}
