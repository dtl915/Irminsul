package use_case.add_child_node;

import use_case.share.EdgeDto;
import use_case.share.NodeDto;

/**
 * Output of use case UC-6, "Manually Add a Child Concept": the result of the added child.
 *
 * @param newNode the new node
 * @param newEdge the edge from its parent
 */
public record AddChildNodeOutputData(NodeDto newNode, EdgeDto newEdge) {

}
