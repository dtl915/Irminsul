package interface_adapter.view_model.settings;

import interface_adapter.view_model.ViewModel;

/** The settings screen's view model. */
public class SettingsViewModel extends ViewModel<SettingsViewState> {

    /** Creates the view model with an empty state. */
    public SettingsViewModel() {
        super("settings", SettingsViewState.empty());
    }

}
