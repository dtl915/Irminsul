package view;

import view.components.MessageBanner;

/**
 * What the graph's banner says about the topic: an error, or a warning that a
 * change wasn't saved. Worked out apart from the banner itself, so it can be
 * tested without JavaFX.
 *
 * @param kind        how the banner looks
 * @param text        the message
 * @param offersRetry whether the banner offers to run the failed expansion again
 */
record TopicBanner(MessageBanner.Kind kind, String text, boolean offersRetry) {

    /** Said after a save failure, so the user knows the expansion itself worked. */
    static final String NOT_SAVED = "The new concepts are shown, but they aren't saved yet.";
    /** Said after a failed expansion, which leaves the graph as it was (UC-2 3c). */
    static final String UNCHANGED = "Your graph hasn't changed.";

    /**
     * The banner for an error on the graph. If an expansion was running, the
     * error is its failure, so the banner names the concept and offers Retry
     * (frame 18).
     *
     * @param error          the error
     * @param expandingTitle the title of the concept being expanded, or null if
     *                       no expansion was running
     * @return the banner
     */
    static TopicBanner forError(String error, String expandingTitle) {
        if (expandingTitle == null) {
            return new TopicBanner(MessageBanner.Kind.ERROR, error, false);
        }
        String text = "Couldn't expand “" + expandingTitle + "”. " + sentence(error) + " " + UNCHANGED;
        return new TopicBanner(MessageBanner.Kind.ERROR, text, true);
    }

    /**
     * The banner for an expansion that worked but wasn't saved (UC-12 3a). It
     * is a warning, never an expansion failure, so it offers no Retry.
     *
     * @param saveMessage why the save failed
     * @return the banner
     */
    static TopicBanner forSaveWarning(String saveMessage) {
        String text = sentence(saveMessage) + " " + NOT_SAVED;
        return new TopicBanner(MessageBanner.Kind.WARNING, text, false);
    }

    /**
     * Ends a message with a full stop if it has none, to put a sentence after it.
     *
     * @param message the message
     * @return the message as a sentence
     */
    private static String sentence(String message) {
        String text = message.strip();
        return text.endsWith(".") || text.endsWith("!") || text.endsWith("?") ? text : text + ".";
    }
}
