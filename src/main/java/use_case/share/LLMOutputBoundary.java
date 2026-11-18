package use_case.share;

public interface LLMOutputBoundary {
    /** No provider is configured: the UI should open the settings screen. */
    void prepareMissingSettingsView();
}
