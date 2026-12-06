package interface_adapter.settings;

import interface_adapter.view_model.settings.SettingsViewModel;
import use_case.settings.SettingsOutputBoundary;
import use_case.settings.SettingsOutputData;

public final class SettingsPresenter implements SettingsOutputBoundary {

    /** The settings dialog's view model. */
    private final SettingsViewModel vm;

    /**
     * Creates the presenter.
     *
     * @param vm the settings' view model
     */
    public SettingsPresenter(SettingsViewModel vm) {
        this.vm = vm;
    }

    @Override
    public void prepareSuccessView(SettingsOutputData outputData) {
        this.vm.setState(
                this.vm.getState().withSaved(outputData.baseUrl(), outputData.modelName(), outputData.hasApiKey()));
    }

    @Override
    public void prepareFailView(String message) {
        this.vm.setState(this.vm.getState().withError(message));
    }

    @Override
    public void prepareCurrentSettingsView(SettingsOutputData outputData) {
        this.vm.setState(
                this.vm.getState().withLoaded(outputData.baseUrl(), outputData.modelName(), outputData.hasApiKey()));
    }
}
