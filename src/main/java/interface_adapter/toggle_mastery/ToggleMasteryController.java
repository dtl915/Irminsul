package interface_adapter.toggle_mastery;

import use_case.toggle_mastery.ToggleMasteryInputBoundary;
import use_case.toggle_mastery.ToggleMasteryInputData;

public class ToggleMasteryController {
    private final ToggleMasteryInputBoundary interactor;

    public ToggleMasteryController(ToggleMasteryInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String nodeId) {
        interactor.execute(new ToggleMasteryInputData(nodeId));
    }
}
