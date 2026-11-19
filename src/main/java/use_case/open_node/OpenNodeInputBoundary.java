package use_case.open_node;

/**
 * Input boundary of use case UC-3, "Open an Expanded Concept Node (View &amp; Mark Visited)", called by the controller.
 * The use case opens a node of the current topic to show its details.
 */
public interface OpenNodeInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node to open
     */
    void execute(OpenNodeInputData inputData);
}
