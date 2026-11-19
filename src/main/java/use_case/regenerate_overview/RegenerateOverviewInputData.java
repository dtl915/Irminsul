package use_case.regenerate_overview;

/**
 * Input of use case UC-4, "Regenerate a Concept's Overview": what is needed when it regenerates an overview.
 *
 * @param nodeId the id of the node whose overview to regenerate
 */
public record RegenerateOverviewInputData(String nodeId) {

}
