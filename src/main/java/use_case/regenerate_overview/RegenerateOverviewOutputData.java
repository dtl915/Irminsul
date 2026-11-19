package use_case.regenerate_overview;

/**
 * Output of use case UC-4, "Regenerate a Concept's Overview": the result of the regenerated overview.
 *
 * @param nodeId the id of the node
 * @param overview the new overview, in markdown
 */
public record RegenerateOverviewOutputData(String nodeId, String overview) {

}
