package interface_adapter.toggle_mastery;

import use_case.toggle_mastery.ToggleMasteryOutputBoundary;
import use_case.toggle_mastery.ToggleMasteryOutputData;

public class ToggleMasteryPresenter implements ToggleMasteryOutputBoundary {

    @Override
    public void prepareSuccessView(ToggleMasteryOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
