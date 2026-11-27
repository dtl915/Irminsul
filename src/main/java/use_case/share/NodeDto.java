package use_case.share;

import entity.ConceptNode;

/**
 * A node of the graph, for the outer layers.
 *
 * @param nodeId   the node's id
 * @param title    the concept's title
 * @param overview the concept's overview, in markdown
 * @param state    the node's mastery state
 * @param expanded whether the node has already been expanded
 */
public record NodeDto(String nodeId, String title, String overview, String state, boolean expanded) {

    /**
     * Copies a node for the outer layers.
     *
     * @param node the node to copy
     * @return the node's DTO
     */
    public static NodeDto from(ConceptNode node) {
        return new NodeDto(node.getId(), node.getTitle(), node.getOverview(), node.getState().name(),
                node.isExpanded());
    }
}
