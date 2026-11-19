package use_case.expand_node;

import java.util.List;

import use_case.share.EdgeDto;
import use_case.share.NodeDto;

/**
 * Output of use case UC-2, "Expand a Concept Node": the result of the
 * expansion.
 *
 * @param node     the expanded node
 * @param newNodes the nodes created by the expansion
 * @param newEdges the edges created by the expansion
 */
public record ExpandNodeOutputData(NodeDto node, List<NodeDto> newNodes, List<EdgeDto> newEdges) {

}
