package use_case.toggle_mastery;

/**
 * Input boundary of use case UC-8, "Toggle Mastery of a Concept Node", called by the controller.
 * The use case toggles whether a node is marked as mastered.
 */
public interface ToggleMasteryInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node whose mastery to toggle
     */
    void execute(ToggleMasteryInputData inputData);
}
