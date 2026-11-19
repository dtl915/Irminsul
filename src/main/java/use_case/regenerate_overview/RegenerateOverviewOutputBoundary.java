package use_case.regenerate_overview;

import use_case.share.LLMOutputBoundary;

/**
 * Output boundary of use case UC-4, "Regenerate a Concept's Overview", implemented by the presenter.
 * The use case has the LLM write a new overview for a node, consistent with its current child nodes.
 */
public interface RegenerateOverviewOutputBoundary extends LLMOutputBoundary {

    /**
     * Presents the result when the overview was regenerated.
     *
     * @param outputData the id of the node and its new overview, in markdown
     */
    void prepareSuccessView(RegenerateOverviewOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
