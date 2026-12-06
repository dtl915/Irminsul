package use_case.expand_node;

import use_case.share.LLMOutputBoundary;

/**
 * Output boundary of use case UC-2, "Expand a Concept Node", implemented by the
 * presenter.
 * The use case has the LLM expand a node into an overview, prerequisite nodes
 * and child nodes.
 */
public interface ExpandNodeOutputBoundary extends LLMOutputBoundary {

    /**
     * Presents the result when the node was expanded.
     *
     * @param outputData the expanded node, plus the new nodes and new edges the
     *                   expansion created
     */
    void prepareSuccessView(ExpandNodeOutputData outputData);

    /**
     * Presents an expansion that worked but couldn't be saved (UC-12 3a): the
     * new nodes are shown as for a success, with a warning that the changes
     * aren't saved. This is not an expansion failure, so nothing is retried.
     *
     * @param outputData the expanded node, plus the new nodes and new edges the
     *                   expansion created
     * @param message    a user-readable description of the save failure
     */
    void prepareSaveFailedView(ExpandNodeOutputData outputData, String message);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
