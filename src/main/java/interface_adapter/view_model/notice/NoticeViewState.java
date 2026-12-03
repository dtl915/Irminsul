package interface_adapter.view_model.notice;

/**
 * What the notice shows: a message that is not tied to one screen.
 *
 * @param message       the message to show, or null if there is none
 * @param offerSettings true if the notice should offer to open the settings screen
 */
public record NoticeViewState(String message, boolean offerSettings) {

    /** Shown when no LLM provider is set. */
    static final String MISSING_SETTINGS = "No API key set. Add your LLM provider details in Settings.";

    /**
     * Returns the state with no message.
     *
     * @return the empty state
     */
    public static NoticeViewState empty() {
        return new NoticeViewState(null, false);
    }

    /**
     * Returns the state telling the user that no LLM provider is set, with an
     * offer to open the settings screen.
     *
     * @return the new state
     */
    public NoticeViewState withMissingSettings() {
        return new NoticeViewState(MISSING_SETTINGS, true);
    }

    /**
     * Returns the state with the notice cleared.
     *
     * @return the new state
     */
    public NoticeViewState cleared() {
        return empty();
    }
}
