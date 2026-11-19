package use_case.add_child_node;

/**
 * Input boundary of use case UC-6, "Manually Add a Child Concept", called by the controller.
 * The use case adds a new child node under an existing node of the current topic.
 */
public interface AddChildNodeInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the parent node and the title of the new child
     */
    void execute(AddChildNodeInputData inputData);
}
