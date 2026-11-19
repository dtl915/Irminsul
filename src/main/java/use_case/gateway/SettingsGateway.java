package use_case.gateway;

import java.util.Optional;

import use_case.exceptions.RepositoryException;

/**
 * Gateway for persisting the user's LLM provider settings.
 */
public interface SettingsGateway {

    /**
     * Saves the user's provider settings, replacing any saved before.
     *
     * @param settings the base URL, model name and API key
     * @throws RepositoryException if the settings cannot be saved
     */
    void saveSettings(ProviderSettings settings);

    /**
     * Loads the user's saved provider settings.
     *
     * @return the settings, or empty if none have been saved yet
     * @throws RepositoryException if the settings file exists but can't be read
     */
    Optional<ProviderSettings> loadSettings();
}
