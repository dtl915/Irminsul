package use_case.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;

class SettingsInteractorTest {

    /** Shown when a field is missing. */
    private static final String REQUIRED = "Base URL, model name, and API key are required";
    /** Shown when the saved settings can't be read. */
    private static final String READ_FAILED = "Couldn't read the saved settings";
    /** Shown when the settings can't be saved. */
    private static final String SAVE_FAILED = "Couldn't save the settings";

    /** The settings gateway the interactor uses. */
    private FakeGateway gateway;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private SettingsInteractor interactor;

    @BeforeEach
    void setUp() {
        gateway = new FakeGateway();
        presenter = new FakePresenter();
        interactor = new SettingsInteractor(gateway, presenter);
    }

    // ---- execute ----

    @Test
    void executeSavesSettingsAndReportsSuccess() {
        interactor.execute(new SettingsInputData("http://api", "model", "key"));

        assertEquals(new ProviderSettings("http://api", "model", "key"), gateway.saved);
        assertEquals(new SettingsOutputData("http://api", "model", true), presenter.success);
        assertNull(presenter.failMessage);
        assertEquals(0, gateway.loadCalls, "a supplied key must not trigger a load");
    }

    @Test
    void executeStripsWhitespaceFromAllFields() {
        interactor.execute(new SettingsInputData("  http://api \n", "\tmodel ", " key  "));

        assertEquals(new ProviderSettings("http://api", "model", "key"), gateway.saved);
        assertEquals(new SettingsOutputData("http://api", "model", true), presenter.success);
    }

    @Test
    void executeWithBlankKeyKeepsSavedKey() {
        gateway.stored = Optional.of(new ProviderSettings("old", "oldModel", "oldKey"));

        interactor.execute(new SettingsInputData("http://new", "newModel", "   "));

        assertEquals(new ProviderSettings("http://new", "newModel", "oldKey"), gateway.saved);
        assertEquals(new SettingsOutputData("http://new", "newModel", true), presenter.success);
    }

    @Test
    void executeWithEmptyKeyKeepsSavedKey() {
        gateway.stored = Optional.of(new ProviderSettings("old", "oldModel", "oldKey"));

        interactor.execute(new SettingsInputData("http://new", "newModel", ""));

        assertEquals("oldKey", gateway.saved.apiKey());
    }

    @Test
    void executeWithBlankKeyAndNothingSavedFails() {
        interactor.execute(new SettingsInputData("http://api", "model", ""));

        assertEquals(REQUIRED, presenter.failMessage);
        assertNull(gateway.saved);
        assertNull(presenter.success);
    }

    @Test
    void executeWithBlankKeyAndSavedBlankKeyFails() {
        gateway.stored = Optional.of(new ProviderSettings("old", "oldModel", "  "));

        interactor.execute(new SettingsInputData("http://api", "model", ""));

        assertEquals(REQUIRED, presenter.failMessage);
        assertNull(gateway.saved);
    }

    @Test
    void executeFailsWhenLoadingSavedKeyThrows() {
        gateway.loadFailure = new RepositoryException("boom");

        interactor.execute(new SettingsInputData("http://api", "model", ""));

        assertEquals(READ_FAILED, presenter.failMessage);
        assertNull(gateway.saved);
        assertNull(presenter.success);
    }

    @Test
    void executeFailsWhenBaseUrlBlank() {
        interactor.execute(new SettingsInputData("   ", "model", "key"));

        assertEquals(REQUIRED, presenter.failMessage);
        assertNull(gateway.saved);
    }

    @Test
    void executeFailsWhenModelNameBlank() {
        interactor.execute(new SettingsInputData("http://api", "", "key"));

        assertEquals(REQUIRED, presenter.failMessage);
        assertNull(gateway.saved);
    }

    @Test
    void executeFailsWhenAllFieldsBlank() {
        interactor.execute(new SettingsInputData("", "", ""));

        assertEquals(REQUIRED, presenter.failMessage);
        assertNull(gateway.saved);
    }

    @Test
    void executeFailsWhenSaveThrows() {
        gateway.saveFailure = new RepositoryException("disk full");

        interactor.execute(new SettingsInputData("http://api", "model", "key"));

        assertEquals(SAVE_FAILED, presenter.failMessage);
        assertNull(presenter.success);
    }

    // ---- loadSettings ----

    @Test
    void loadSettingsReportsSavedSettingsWithoutKey() {
        gateway.stored = Optional.of(new ProviderSettings("http://api", "model", "secret"));

        interactor.loadSettings();

        assertEquals(new SettingsOutputData("http://api", "model", true), presenter.current);
        assertNull(presenter.failMessage);
        assertNull(presenter.success);
    }

    @Test
    void loadSettingsReportsEmptyWhenNothingSaved() {
        interactor.loadSettings();

        assertEquals(new SettingsOutputData("", "", false), presenter.current);
        assertFalse(presenter.current.hasApiKey());
        assertNull(presenter.failMessage);
    }

    @Test
    void loadSettingsFailsWhenGatewayThrows() {
        gateway.loadFailure = new RepositoryException("corrupt");

        interactor.loadSettings();

        assertEquals(READ_FAILED, presenter.failMessage);
        assertNull(presenter.current);
    }

    @Test
    void loadSettingsDoesNotSave() {
        gateway.stored = Optional.of(new ProviderSettings("a", "b", "c"));

        interactor.loadSettings();

        assertNull(gateway.saved);
        assertTrue(presenter.calls.contains("current"));
        assertEquals(1, presenter.calls.size());
    }

    // ---- fakes ----

    private static final class FakeGateway implements SettingsGateway {
        /** The settings stored, if any. */
        private Optional<ProviderSettings> stored = Optional.empty();
        /** Thrown when loading, if set. */
        private RepositoryException loadFailure;
        /** Thrown when saving, if set. */
        private RepositoryException saveFailure;
        /** The settings last saved. */
        private ProviderSettings saved;
        /** How many times the settings were loaded. */
        private int loadCalls;

        @Override
        public void saveSettings(ProviderSettings settings) {
            if (saveFailure != null) {
                throw saveFailure;
            }
            saved = settings;
            stored = Optional.of(settings);
        }

        @Override
        public Optional<ProviderSettings> loadSettings() {
            loadCalls++;
            if (loadFailure != null) {
                throw loadFailure;
            }
            return stored;
        }
    }

    private static final class FakePresenter implements SettingsOutputBoundary {
        /** The calls made to the fakes, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The success output reported, or null. */
        private SettingsOutputData success;
        /** The current settings reported, or null. */
        private SettingsOutputData current;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(SettingsOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }

        @Override
        public void prepareCurrentSettingsView(SettingsOutputData outputData) {
            calls.add("current");
            current = outputData;
        }
    }
}
