package use_case.toggle_mastery;

public interface ToggleMasteryOutputBoundary {
    void prepareSuccessView(ToggleMasteryOutputData outputData);

    void prepareFailView(String message);
}
