package use_case.expand_node;

/**
 * Input boundary of use case UC-2, "Expand a Concept Node", called by the
 * controller.
 * The use case has the LLM expand a node into an overview, prerequisite nodes
 * and child nodes.
 */
public interface ExpandNodeInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node to expand
     */
    void execute(ExpandNodeInputData inputData);
}
