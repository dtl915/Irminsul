package interface_adapter.startup;

import use_case.startup.StartupInputBoundary;
import use_case.startup.StartupInputData;

public class StartupController {
    private final StartupInputBoundary interactor;

    public StartupController(StartupInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void start() {
        interactor.execute(new StartupInputData());
    }

    public void shutdown() {
        interactor.shutdown();
    }
}
