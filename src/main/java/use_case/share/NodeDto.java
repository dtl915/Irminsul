package use_case.share;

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

}
