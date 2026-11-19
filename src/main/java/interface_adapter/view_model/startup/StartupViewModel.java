package interface_adapter.view_model.startup;

import interface_adapter.view_model.ViewModel;

/** The startup screen's view model. */
public class StartupViewModel extends ViewModel<StartupViewState> {

    /** Creates the view model with an empty state. */
    public StartupViewModel() {
        super("startup", StartupViewState.empty());
    }

}
