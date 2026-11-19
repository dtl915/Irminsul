package use_case.regenerate_overview;

/**
 * Input boundary of use case UC-4, "Regenerate a Concept's Overview", called by
 * the controller.
 * The use case has the LLM write a new overview for a node, consistent with its
 * current child nodes.
 */
public interface RegenerateOverviewInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node whose overview to regenerate
     */
    void execute(RegenerateOverviewInputData inputData);
}
