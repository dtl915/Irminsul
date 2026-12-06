package interface_adapter.startup;

import use_case.startup.StartupInputBoundary;
import use_case.startup.StartupInputData;

public class StartupController {
    /** The use case this controller runs. */
    private final StartupInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public StartupController(StartupInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Starts the workspace: takes the instance lock and loads the saved topics. */
    public void start() {
        interactor.execute(new StartupInputData());
    }

    /** Releases the instance lock when the app closes. */
    public void shutdown() {
        interactor.shutdown();
    }
}
