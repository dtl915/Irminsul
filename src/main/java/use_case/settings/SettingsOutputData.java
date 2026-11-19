package use_case.settings;

/**
 * Output of use case UC-11, "Configure API Settings": the result of the current settings.
 *
 * @param baseUrl the provider's base URL
 * @param modelName the model in use
 * @param hasApiKey whether an API key is saved (the key itself is never exposed)
 */
public record SettingsOutputData(String baseUrl, String modelName, boolean hasApiKey) {

}
