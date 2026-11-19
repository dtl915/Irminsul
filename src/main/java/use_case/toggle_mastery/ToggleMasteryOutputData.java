package use_case.toggle_mastery;

/**
 * Output of use case UC-8, "Toggle Mastery of a Concept Node": the result of the mastery toggle.
 *
 * @param nodeId the id of the node
 * @param newState the node's new mastery state
 */
public record ToggleMasteryOutputData(String nodeId, String newState) {

}
