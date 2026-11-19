package use_case.settings;

/**
 * Input boundary of use case UC-11, "Configure API Settings", called by the
 * controller.
 * The use case manages the user's LLM provider settings.
 */
public interface SettingsInputBoundary {

    /**
     * Saves the settings, replacing any saved before.
     * The result is reported through the output boundary.
     *
     * @param inputData the new provider settings to save
     */
    void execute(SettingsInputData inputData);

    /**
     * Loads the saved settings, for example so the settings screen can show
     * them. The result is reported through the output boundary.
     */
    void loadSavedSettings();

    /**
     * Loads the settings currently in effect and presents them through
     * {@link SettingsOutputBoundary#prepareCurrentSettingsView}.
     */
    void loadCurrentSettings();
}
