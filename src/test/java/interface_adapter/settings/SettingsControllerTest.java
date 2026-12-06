package interface_adapter.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import use_case.settings.SettingsInputBoundary;
import use_case.settings.SettingsInputData;

class SettingsControllerTest {

    /** What the controller passed to execute. */
    private final List<SettingsInputData> executed = new ArrayList<>();
    /** How many times the controller asked for the settings. */
    private int loads;
    /** The controller under test. */
    private SettingsController controller;

    @BeforeEach
    void setUp() {
        executed.clear();
        loads = 0;
        controller = new SettingsController(new SettingsInputBoundary() {
            @Override
            public void execute(SettingsInputData inputData) {
                executed.add(inputData);
            }

            @Override
            public void loadSettings() {
                loads++;
            }
        });
    }

    @Test
    void executePassesValuesToInteractor() {
        controller.execute("u", "m", "k");
        assertEquals(List.of(new SettingsInputData("u", "m", "k")), executed);
    }

    @Test
    void executeConvertsNullsToEmptyStrings() {
        controller.execute(null, null, null);
        assertEquals(List.of(new SettingsInputData("", "", "")), executed);
    }

    @Test
    void executeConvertsEachNullIndependently() {
        controller.execute("u", null, "k");
        assertEquals(new SettingsInputData("u", "", "k"), executed.get(0));
    }

    @Test
    void loadCurrentCallsLoadSettings() {
        controller.loadCurrent();
        assertEquals(1, loads);
        assertEquals(0, executed.size());
    }
}
