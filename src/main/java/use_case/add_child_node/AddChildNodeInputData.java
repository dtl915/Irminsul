package use_case.add_child_node;

/**
 * Input of use case UC-6, "Manually Add a Child Concept": what is needed when it adds a child node.
 *
 * @param parentId the id of the parent node
 * @param childTitle the title of the new child
 */
public record AddChildNodeInputData(String parentId, String childTitle) {

}
