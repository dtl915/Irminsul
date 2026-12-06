package interface_adapter.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.settings.SettingsViewModel;
import interface_adapter.view_model.settings.SettingsViewState;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;
import use_case.settings.SettingsInteractor;

/** Whole use case wired together: controller -> interactor -> presenter -> view model. */
class SettingsFlowTest {

    /** The settings gateway the use case uses. */
    private Gateway gateway;
    /** The settings dialog's view model. */
    private SettingsViewModel vm;
    /** Starts the use case, as the view would. */
    private SettingsController controller;

    @BeforeEach
    void setUp() {
        gateway = new Gateway();
        vm = new SettingsViewModel();
        controller = new SettingsController(new SettingsInteractor(gateway, new SettingsPresenter(vm)));
    }

    @Test
    void loadWithNothingSavedShowsEmptyForm() {
        controller.loadCurrent();
        assertEquals(SettingsViewState.empty(), vm.getState());
    }

    @Test
    void saveThenLoadRoundTripsWithoutExposingKey() {
        controller.execute(" http://api ", " model ", " secret ");
        assertEquals(new SettingsViewState("http://api", "model", true, true, null), vm.getState());
        assertEquals(new ProviderSettings("http://api", "model", "secret"), gateway.stored.get());

        controller.loadCurrent();
        assertEquals(new SettingsViewState("http://api", "model", true, false, null), vm.getState());
    }

    @Test
    void blankKeyOnResaveKeepsExistingKey() {
        controller.execute("u", "m", "secret");
        controller.execute("u2", "m2", null);

        assertEquals(new ProviderSettings("u2", "m2", "secret"), gateway.stored.get());
        assertEquals(true, vm.getState().saveConfirmed());
    }

    @Test
    void invalidInputShowsError() {
        controller.execute("", "m", "k");
        assertEquals("Base URL, model name, and API key are required", vm.getState().errorMessage());
        assertEquals(Optional.empty(), gateway.stored);
    }

    @Test
    void gatewayFailuresShowErrors() {
        gateway.fail = true;

        controller.loadCurrent();
        assertEquals("Couldn't read the saved settings", vm.getState().errorMessage());

        controller.execute("u", "m", "k");
        assertEquals("Couldn't save the settings", vm.getState().errorMessage());
    }

    private static final class Gateway implements SettingsGateway {
        /** The settings stored, if any. */
        private Optional<ProviderSettings> stored = Optional.empty();
        /** Whether the gateway fails. */
        private boolean fail;

        @Override
        public void saveSettings(ProviderSettings settings) {
            if (fail) {
                throw new RepositoryException("x");
            }
            stored = Optional.of(settings);
        }

        @Override
        public Optional<ProviderSettings> loadSettings() {
            if (fail) {
                throw new RepositoryException("x");
            }
            return stored;
        }
    }
}
