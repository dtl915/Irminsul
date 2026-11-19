package use_case.settings;

/**
 * Output boundary of use case UC-11, "Configure API Settings", implemented by the presenter.
 * The use case manages the user's LLM provider settings.
 */
public interface SettingsOutputBoundary {

    /**
     * Presents the result when the settings were saved.
     *
     * @param outputData the saved base URL and model name, and whether an API key is saved
     */
    void prepareSuccessView(SettingsOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);

    /**
     * Presents the current settings, in response to a load request.
     *
     * @param outputData the current base URL and model name, and whether an API key is saved
     */
    void prepareCurrentSettingsView(SettingsOutputData outputData);
}
