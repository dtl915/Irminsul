package interface_adapter.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.settings.SettingsViewModel;
import interface_adapter.view_model.settings.SettingsViewState;
import use_case.settings.SettingsOutputData;

class SettingsPresenterTest {

    /** The settings dialog's view model. */
    private SettingsViewModel vm;
    /** The presenter under test. */
    private SettingsPresenter presenter;
    /** The change events the view model fired. */
    private List<Object> events;

    @BeforeEach
    void setUp() {
        vm = new SettingsViewModel();
        events = new ArrayList<>();
        vm.addPropertyChangeListener(e -> events.add(e.getNewValue()));
        presenter = new SettingsPresenter(vm);
    }

    @Test
    void successViewShowsSavedValuesWithConfirmation() {
        presenter.prepareSuccessView(new SettingsOutputData("u", "m", true));

        assertEquals(new SettingsViewState("u", "m", true, true, null), vm.getState());
        assertEquals(1, events.size());
    }

    @Test
    void failViewSetsErrorAndKeepsValues() {
        presenter.prepareCurrentSettingsView(new SettingsOutputData("u", "m", true));
        presenter.prepareFailView("oops");

        assertEquals(new SettingsViewState("u", "m", true, false, "oops"), vm.getState());
        assertEquals(2, events.size());
    }

    @Test
    void failViewClearsEarlierConfirmation() {
        presenter.prepareSuccessView(new SettingsOutputData("u", "m", true));
        presenter.prepareFailView("oops");

        assertEquals(false, vm.getState().saveConfirmed());
    }

    @Test
    void currentSettingsViewLoadsWithoutConfirmation() {
        presenter.prepareFailView("old error");
        presenter.prepareCurrentSettingsView(new SettingsOutputData("u", "m", false));

        assertEquals(new SettingsViewState("u", "m", false, false, null), vm.getState());
    }

    @Test
    void successAfterErrorClearsError() {
        presenter.prepareFailView("oops");
        presenter.prepareSuccessView(new SettingsOutputData("u", "m", true));

        assertEquals(null, vm.getState().errorMessage());
    }
}
