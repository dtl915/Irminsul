package use_case.settings;

/**
 * Input of use case UC-11, "Configure API Settings": what is needed when it saves the provider settings.
 *
 * @param baseUrl the provider's base URL
 * @param modelName the model to use
 * @param apiKey the API key
 */
public record SettingsInputData(String baseUrl, String modelName, String apiKey) {

}
