package interface_adapter.view_model.settings;

import interface_adapter.view_model.ViewModel;

public class SettingsViewModel extends ViewModel<SettingsViewState> {

    public SettingsViewModel() {
        super("settings", SettingsViewState.empty());
    }

}
