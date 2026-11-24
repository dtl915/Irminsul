package use_case.settings;

import java.util.Optional;

import data_access.LocalSettingsGateway;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import interface_adapter.settings.SettingsPresenter;;

public class SettingsInteractor implements SettingsInputBoundary {

    LocalSettingsGateway settingsGateway;
    SettingsPresenter presenter;

    public SettingsInteractor() {
        settingsGateway = new LocalSettingsGateway();
        presenter = new SettingsPresenter();
    }

    @Override
    public void execute(SettingsInputData inputData) {
    }

    @Override
    public void loadSettings() {
        Optional<ProviderSettings> saved;
        try {
            saved = settingsGateway.loadSettings();
        } catch (RepositoryException e) {
            presenter.prepareFailView("Couldn't read the saved settings");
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
