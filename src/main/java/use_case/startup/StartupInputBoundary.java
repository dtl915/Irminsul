package use_case.startup;

public interface StartupInputBoundary {
    void execute(StartupInputData inputData);

    void shutdown();
}
