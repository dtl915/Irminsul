package use_case.rename_node;

/**
 * Input boundary of use case UC-5, "Rename a Concept Node", called by the controller.
 * The use case renames a node of the current topic.
 */
public interface RenameNodeInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node and its new title
     */
    void execute(RenameNodeInputData inputData);
}
