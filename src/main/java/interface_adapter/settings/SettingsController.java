package interface_adapter.settings;

import use_case.settings.SettingsInputBoundary;
import use_case.settings.SettingsInputData;

public class SettingsController {
    /** The use case this controller runs. */
    private final SettingsInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public SettingsController(SettingsInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Asks for the saved settings, to fill the settings form. */
    public void loadCurrent() {
        interactor.loadSettings();
    }

    /**
     * Turns null into an empty string, since the use case works on strings only.
     *
     * @param s the text from the form, possibly null
     * @return the text, or an empty string
     */
    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /**
     * Asks to save the provider settings.
     *
     * @param baseUrl   the provider's base URL
     * @param modelName the model to use
     * @param apiKey    the API key; blank keeps the saved one
     */
    public void execute(String baseUrl, String modelName, String apiKey) {
        interactor.execute(new SettingsInputData(nullToEmpty(baseUrl), nullToEmpty(modelName), nullToEmpty(apiKey)));
    }
}
