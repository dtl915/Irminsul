package view;

/**
 * Tells which errors in a view model's states are new. A view model tells its
 * listeners of every change, and some changes carry an earlier error forward;
 * this keeps a banner the user closed from coming back for the same error.
 */
final class FreshError {

    /** The state whose error was last shown, or null if none is. */
    private Object shownState;

    /**
     * Tells whether a state's error should be shown.
     *
     * @param state the view model's new state
     * @param error its error, or null if it has none
     * @return true if it has an error that wasn't shown for an equal state
     */
    boolean isNew(Object state, String error) {
        if (error == null) {
            shownState = null;
            return false;
        }
        if (state.equals(shownState)) {
            return false;
        }
        shownState = state;
        return true;
    }

    /** Forgets the error shown, so the same error shows again: the user tried again. */
    void forget() {
        shownState = null;
    }
}
