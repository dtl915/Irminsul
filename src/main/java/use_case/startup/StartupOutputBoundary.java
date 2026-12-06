package use_case.startup;

/**
 * Output boundary of use case UC-14, "Initialize Application Workspace &amp; Manage Storage Locks",
 * implemented by the presenter.
 * The use case starts the application: takes the single-instance lock and lists the saved topics.
 */
public interface StartupOutputBoundary {

    /**
     * Presents the result when the application started and the saved topics were listed.
     *
     * @param outputData summaries of the saved topics
     */
    void prepareSuccessView(StartupOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);

    /**
     * Tells the user that another instance of the application is already
     * running, so this one cannot start.
     */
    void prepareInstanceExistView();
}
