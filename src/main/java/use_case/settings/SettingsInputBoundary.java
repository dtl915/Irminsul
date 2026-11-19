package use_case.settings;

public interface SettingsInputBoundary {
    void execute(SettingsInputData inputData);

    void loadSettings();

    void loadCurrent();
}
