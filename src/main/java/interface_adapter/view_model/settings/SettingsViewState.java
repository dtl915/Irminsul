package interface_adapter.view_model.settings;

/**
 * What the settings screen shows. The API key itself is never part of it.
 *
 * @param baseUrl       the provider's base URL
 * @param modelName     the model name
 * @param hasApiKey     whether an API key has been saved
 * @param saveConfirmed whether the input settings is saved
 * @param errorMessage  the error to show, or null if there is none
 */
public record SettingsViewState(String baseUrl, String modelName, boolean hasApiKey,
        boolean saveConfirmed, String errorMessage) {

    /**
     * Before anything is loaded: an empty form.
     *
     * @return the empty state
     */
    public static SettingsViewState empty() {
        return new SettingsViewState("", "", false, false, null);
    }

    /**
     * The current settings, loaded when the view loads.
     *
     * @param url      the provider's base URL
     * @param model    the model name
     * @param keySaved whether an API key is saved
     * @return the new state
     */
    public SettingsViewState withLoaded(String url, String model, boolean keySaved) {
        return new SettingsViewState(url, model, keySaved, false, null);
    }

    /**
     * After a successful save: the saved values, plus the confirmation.
     *
     * @param url      the provider's base URL
     * @param model    the model name
     * @param keySaved whether an API key is saved
     * @return the new state
     */
    public SettingsViewState withSaved(String url, String model, boolean keySaved) {
        return new SettingsViewState(url, model, keySaved, true, null);
    }

    /**
     * An error; clears any earlier confirmation.
     *
     * @param message the error to show
     * @return the new state
     */
    public SettingsViewState withError(String message) {
        return new SettingsViewState(baseUrl, modelName, hasApiKey, false, message);
    }
}
