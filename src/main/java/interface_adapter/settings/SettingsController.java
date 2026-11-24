package interface_adapter.settings;

import use_case.settings.SettingsInputBoundary;
import use_case.settings.SettingsInputData;

public class SettingsController {
    private final SettingsInputBoundary interactor;

    public SettingsController(SettingsInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void loadCurrent() {
        interactor.loadSettings();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    public void execute(String baseUrl, String modelName, String apiKey) {
        interactor.execute(new SettingsInputData(nullToEmpty(baseUrl), nullToEmpty(modelName), nullToEmpty(apiKey)));
    }
}
