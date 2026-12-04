package view;

import javafx.scene.layout.Region;

/**
 * What the concept actions need from the window around the screens: a place
 * for dialogs, and a way to ask for a concept's conversation. The main window
 * implements it; it alone decides which screen is shown.
 */
public interface DialogHost {

    /**
     * Shows a dialog over everything, replacing any dialog shown.
     *
     * @param dialog the dialog
     */
    void showDialog(Region dialog);

    /** Removes the dialog shown, if any. */
    void closeDialog();

    /**
     * Opens a concept's conversation.
     *
     * @param nodeId the concept's id
     */
    void openConversation(String nodeId);

    /**
     * Opens a concept's conversation and asks a question there.
     *
     * @param nodeId   the concept's id
     * @param question the question, as typed
     */
    void askQuestion(String nodeId, String question);
}
