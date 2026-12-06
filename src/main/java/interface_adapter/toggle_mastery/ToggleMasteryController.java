package interface_adapter.toggle_mastery;

import use_case.toggle_mastery.ToggleMasteryInputBoundary;
import use_case.toggle_mastery.ToggleMasteryInputData;

/** Controller of use case UC-8, "Toggle Mastery of a Concept Node": passes the user's request to the use case. */
public class ToggleMasteryController {
    /** The use case this controller runs. */
    private final ToggleMasteryInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case's input boundary
     */
    public ToggleMasteryController(ToggleMasteryInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks the use case to toggle a node's mastery.
     *
     * @param nodeId the id of the node to toggle
     */
    public void execute(String nodeId) {
        interactor.execute(new ToggleMasteryInputData(nodeId));
    }
}
