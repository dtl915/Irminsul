package use_case.startup;

public interface StartupOutputBoundary {
    void prepareSuccessView(StartupOutputData outputData);

    void prepareFailView(String message);

    void prepareInstanceExistView();
}
