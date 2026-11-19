package use_case.toggle_mastery;

/**
 * Output boundary of use case UC-8, "Toggle Mastery of a Concept Node", implemented by the presenter.
 * The use case toggles whether a node is marked as mastered.
 */
public interface ToggleMasteryOutputBoundary {

    /**
     * Presents the result when the mastery flag was toggled.
     *
     * @param outputData the id of the node and its new mastery state
     */
    void prepareSuccessView(ToggleMasteryOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
