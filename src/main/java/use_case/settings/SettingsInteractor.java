package use_case.settings;

import java.util.Optional;

import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;

public final class SettingsInteractor implements SettingsInputBoundary {

    /** Shown when the saved settings can't be read. */
    private static final String READ_FAILED = "Couldn't read the saved settings";

    /** Where the settings are read from and saved to. */
    private final SettingsGateway settingsGateway;
    /** Where the results are sent. */
    private final SettingsOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param settingsGateway where the settings are saved
     * @param presenter       told the outcome
     */
    public SettingsInteractor(SettingsGateway settingsGateway, SettingsOutputBoundary presenter) {
        this.settingsGateway = settingsGateway;
        this.presenter = presenter;
    }

    @Override
    public void execute(SettingsInputData inputData) {
        String baseUrl = inputData.baseUrl().strip();
        String modelName = inputData.modelName().strip();
        String apiKey = inputData.apiKey().strip();

        if (apiKey.isBlank()) {
            try {
                apiKey = settingsGateway.loadSettings()
                        .map(ProviderSettings::apiKey)
                        .orElse("");
            } catch (RepositoryException e) {
                presenter.prepareFailView(READ_FAILED);
                return;
            }
        }

        if (baseUrl.isBlank() || modelName.isBlank() || apiKey.isBlank()) {
            presenter.prepareFailView("Base URL, model name, and API key are required");
            return;
        }

        try {
            settingsGateway.saveSettings(new ProviderSettings(baseUrl, modelName, apiKey));
        } catch (RepositoryException e) {
            presenter.prepareFailView("Couldn't save the settings");
            return;
        }
        presenter.prepareSuccessView(new SettingsOutputData(baseUrl, modelName, true));
    }

    @Override
    public void loadSettings() {
        Optional<ProviderSettings> saved;
        try {
            saved = settingsGateway.loadSettings();
        } catch (RepositoryException e) {
            presenter.prepareFailView(READ_FAILED);
            return;
        }

        if (saved.isEmpty()) {
            presenter.prepareCurrentSettingsView(new SettingsOutputData("", "", false));
        } else {
            ProviderSettings s = saved.get();
            presenter.prepareCurrentSettingsView(new SettingsOutputData(s.baseUrl(), s.modelName(), true));
        }
    }
}
