package use_case.gateway;

/**
 * The user's LLM provider settings.
 *
 * @param baseUrl   the provider's base URL
 * @param modelName the model to use
 * @param apiKey    the API key
 */
public record ProviderSettings(String baseUrl, String modelName, String apiKey) {

}
