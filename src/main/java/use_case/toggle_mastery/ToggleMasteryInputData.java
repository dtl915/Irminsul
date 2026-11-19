package use_case.toggle_mastery;

/**
 * Input of use case UC-8, "Toggle Mastery of a Concept Node": what is needed when it toggles a node's mastery.
 *
 * @param nodeId the id of the node to toggle
 */
public record ToggleMasteryInputData(String nodeId) {

}
