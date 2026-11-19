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
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
