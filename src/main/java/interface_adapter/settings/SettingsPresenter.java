package interface_adapter.settings;

import use_case.settings.SettingsOutputBoundary;
import use_case.settings.SettingsOutputData;

public class SettingsPresenter implements SettingsOutputBoundary {

    @Override
    public void prepareSuccessView(SettingsOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareCurrentSettingsView(SettingsOutputData outputData) {
    }
}
