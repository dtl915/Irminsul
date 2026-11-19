package use_case.share;

/**
 * Output boundary shared by every use case that calls the LLM. It carries
 * the failure all of them have in common: no provider is configured.
 */
public interface LLMOutputBoundary {

    /**
     * Presents the case where no provider is configured, so the UI should
     * open the settings screen.
     */
    void prepareMissingSettingsView();
}
