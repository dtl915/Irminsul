package use_case.startup;

/**
 * Input boundary of use case UC-14, "Initialize Application Workspace &amp;
 * Manage Storage Locks", called by the controller.
 * The use case starts the application: takes the single-instance lock and lists
 * the saved topics.
 */
public interface StartupInputBoundary {

    /**
     * Starts the application. The result is reported through the output
     * boundary.
     *
     * @param inputData input data for startup
     */
    void execute(StartupInputData inputData);

    /**
     * Shuts the application down and releases the instance lock.
     * Safe to call more than once.
     */
    void shutdown();
}
