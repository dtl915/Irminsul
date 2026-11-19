package interface_adapter.view_model.settings;

/** What the settings screen shows. The API key itself is never part of it. */
public record SettingsViewState(String baseUrl, String modelName, boolean hasApiKey,
        boolean saveConfirmed, String errorMessage) {

    /** Before anything is loaded: an empty form. */
    public static SettingsViewState empty() {
        return new SettingsViewState("", "", false, false, null);
    }

    /** The current settings, loaded when the screen opens. */
    public SettingsViewState withLoaded(String url, String model, boolean keySaved) {
        return new SettingsViewState(url, model, keySaved, false, null);
    }

    /** After a successful save: the saved values, plus the confirmation. */
    public SettingsViewState withSaved(String url, String model, boolean keySaved) {
        return new SettingsViewState(url, model, keySaved, true, null);
    }

    /** An error; clears any earlier confirmation. */
    public SettingsViewState withError(String message) {
        return new SettingsViewState(baseUrl, modelName, hasApiKey, false, message);
    }
}