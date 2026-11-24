package interface_adapter.view_model.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import interface_adapter.view_model.ViewModel;

class SettingsViewStateTest {

    @Test
    void emptyStateIsBlank() {
        SettingsViewState s = SettingsViewState.empty();
        assertEquals("", s.baseUrl());
        assertEquals("", s.modelName());
        assertFalse(s.hasApiKey());
        assertFalse(s.saveConfirmed());
        assertNull(s.errorMessage());
    }

    @Test
    void withLoadedClearsConfirmationAndError() {
        SettingsViewState s = SettingsViewState.empty().withError("x").withLoaded("u", "m", true);
        assertEquals(new SettingsViewState("u", "m", true, false, null), s);
    }

    @Test
    void withSavedSetsConfirmationAndClearsError() {
        SettingsViewState s = SettingsViewState.empty().withError("x").withSaved("u", "m", true);
        assertEquals(new SettingsViewState("u", "m", true, true, null), s);
    }

    @Test
    void withErrorKeepsValuesAndClearsConfirmation() {
        SettingsViewState s = SettingsViewState.empty().withSaved("u", "m", true).withError("bad");
        assertEquals("u", s.baseUrl());
        assertEquals("m", s.modelName());
        assertTrue(s.hasApiKey());
        assertFalse(s.saveConfirmed());
        assertEquals("bad", s.errorMessage());
    }

    @Test
    void viewModelStartsEmptyWithViewName() {
        SettingsViewModel vm = new SettingsViewModel();
        assertEquals("settings", vm.getViewName());
        assertEquals(SettingsViewState.empty(), vm.getState());
    }

    @Test
    void viewModelNotifiesListenersOnSetState() {
        SettingsViewModel vm = new SettingsViewModel();
        List<Object> seen = new ArrayList<>();
        vm.addPropertyChangeListener(e -> {
            assertEquals(ViewModel.STATE_PROPERTY, e.getPropertyName());
            seen.add(e.getNewValue());
        });
        SettingsViewState next = SettingsViewState.empty().withSaved("u", "m", true);

        vm.setState(next);

        assertEquals(List.of(next), seen);
        assertEquals(next, vm.getState());
    }
}
