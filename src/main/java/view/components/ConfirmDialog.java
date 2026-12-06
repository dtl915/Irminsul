package view.components;

import java.util.List;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * A dialog card asking the user to confirm, or just to acknowledge, something
 * (storyboard frames 17 and 19): a warning icon and title, a message, an
 * optional list of items (such as the concepts a deletion removes) and either
 * Cancel plus a confirm button, or OK only. Show it with
 * {@code MainWindow.showDialog}.
 */
public class ConfirmDialog extends VBox {

    /** The space between the dialog's parts. */
    private static final double SPACING = 16;
    /** The dialog's width. */
    private static final double DIALOG_WIDTH = 520;
    /** The space between the warning icon and the heading. */
    private static final double HEADER_SPACING = 12;
    /** The size of the warning icon, in pixels. */
    private static final double ICON_SIZE = 24;
    /** The space between the listed items. */
    private static final double LIST_SPACING = 4;
    /** The space between the buttons. */
    private static final double BUTTON_SPACING = 12;

    /** A short note under the items. */
    private final Label footnote = new Label();
    /** Called when the user confirms. */
    private Runnable onConfirm = () -> { };
    /** Called when the user cancels. */
    private Runnable onCancel = () -> { };

    /**
     * Creates the dialog.
     *
     * @param title        the dialog's title
     * @param message      the explanation under the title
     * @param items        items to list under the message; empty for none
     * @param confirmLabel the confirm button's label, such as "Delete" or "OK"
     * @param cancelLabel  the cancel button's label, or null for OK only
     * @param danger       true to draw the confirm button in red (destructive)
     */
    public ConfirmDialog(String title, String message, List<String> items, String confirmLabel,
            String cancelLabel, boolean danger) {
        getStyleClass().addAll("dialog", "confirm-dialog");
        setSpacing(SPACING);
        setMaxWidth(Region.USE_PREF_SIZE);
        setMaxHeight(Region.USE_PREF_SIZE);
        setPrefWidth(DIALOG_WIDTH);

        Label heading = new Label(title);
        heading.getStyleClass().add("dialog-title");
        heading.setWrapText(true);
        HBox header = new HBox(HEADER_SPACING, Icons.icon(Icons.Shape.WARNING, ICON_SIZE), heading);
        header.getStyleClass().add("dialog-warning");
        header.setAlignment(Pos.CENTER_LEFT);

        Label body = new Label(message);
        body.getStyleClass().add("dialog-message");
        body.setWrapText(true);
        getChildren().addAll(header, body);

        if (!items.isEmpty()) {
            VBox list = new VBox(LIST_SPACING);
            list.getStyleClass().add("dialog-items");
            for (String item : items) {
                Label entry = new Label("•  " + item);
                entry.setWrapText(true);
                list.getChildren().add(entry);
            }
            getChildren().add(list);
        }

        footnote.getStyleClass().add("dialog-footnote");
        footnote.setWrapText(true);
        footnote.setVisible(false);
        footnote.setManaged(false);
        getChildren().add(footnote);

        Button confirm = new Button(confirmLabel);
        confirm.getStyleClass().add(danger ? "button-danger" : "button-primary");
        confirm.setDefaultButton(true);
        confirm.setOnAction(event -> onConfirm.run());
        HBox buttons = new HBox(BUTTON_SPACING);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        if (cancelLabel != null) {
            Button cancel = new Button(cancelLabel);
            cancel.getStyleClass().add("button-secondary");
            cancel.setCancelButton(true);
            cancel.setOnAction(event -> onCancel.run());
            buttons.getChildren().add(cancel);
        }
        buttons.getChildren().add(confirm);
        getChildren().add(buttons);
    }

    /**
     * Sets what happens when the user confirms (or presses OK).
     *
     * @param onConfirm what to do
     */
    public void setOnConfirm(Runnable onConfirm) {
        this.onConfirm = onConfirm;
    }

    /**
     * Shows a short note under the items. For example: "This can't be undone."
     *
     * @param text the note
     */
    public void setFootnote(String text) {
        footnote.setText(text);
        footnote.setVisible(true);
        footnote.setManaged(true);
    }

    /**
     * Sets what happens when the user cancels.
     *
     * @param onCancel what to do
     */
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }
}
