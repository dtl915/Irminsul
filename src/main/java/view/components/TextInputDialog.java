package view.components;

import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * A dialog card asking for one line of text, such as a new name (storyboard
 * frames 09 and 10): a title, a labelled field, Cancel and a confirm button.
 * Show it with {@code MainWindow.showDialog}. Enter confirms and Escape
 * cancels. It passes on whatever was typed; checking it is the use case's job.
 */
public class TextInputDialog extends VBox {

    /** The space between the dialog's parts. */
    private static final double SPACING = 16;
    /** The dialog's width. */
    private static final double DIALOG_WIDTH = 480;
    /** The size of the close icon, in pixels. */
    private static final double CLOSE_ICON_SIZE = 18;
    /** The space between the header's parts. */
    private static final double HEADER_SPACING = 12;
    /** The size of the title's icon, in pixels. */
    private static final double TITLE_ICON_SIZE = 22;
    /** The space between the field and its label. */
    private static final double FIELD_SPACING = 6;
    /** The space between the buttons. */
    private static final double BUTTON_SPACING = 12;

    /** Where the user types. */
    private final TextField field = new TextField();
    /** Called with the text when the user confirms. */
    private Consumer<String> onConfirm = text -> { };
    /** Called when the user cancels. */
    private Runnable onCancel = () -> { };

    /**
     * Creates the dialog.
     *
     * @param title        the dialog's title
     * @param label        the field's label
     * @param placeholder  the hint shown while the field is empty
     * @param confirmLabel the confirm button's label, such as "Rename"
     */
    public TextInputDialog(String title, String label, String placeholder, String confirmLabel) {
        this(null, title, label, placeholder, confirmLabel);
    }

    /**
     * Creates the dialog with an icon before its title.
     *
     * @param icon         the icon, or null for none
     * @param title        the dialog's title
     * @param label        the field's label
     * @param placeholder  the hint shown while the field is empty
     * @param confirmLabel the confirm button's label, such as "Rename"
     */
    public TextInputDialog(Icons.Shape icon, String title, String label, String placeholder, String confirmLabel) {
        getStyleClass().addAll("dialog", "text-input-dialog");
        setSpacing(SPACING);
        setMaxWidth(Region.USE_PREF_SIZE);
        setMaxHeight(Region.USE_PREF_SIZE);
        setPrefWidth(DIALOG_WIDTH);

        Label heading = new Label(title);
        heading.getStyleClass().add("dialog-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button();
        close.getStyleClass().add("icon-button");
        close.setGraphic(Icons.icon(Icons.Shape.CLOSE, CLOSE_ICON_SIZE));
        close.setOnAction(event -> onCancel.run());
        HBox header = new HBox(HEADER_SPACING, heading, spacer, close);
        if (icon != null) {
            header.getChildren().add(0, Icons.icon(icon, TITLE_ICON_SIZE));
        }
        header.getStyleClass().add("dialog-title-row");
        header.setAlignment(Pos.CENTER_LEFT);

        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("field-label");
        field.setPromptText(placeholder);
        field.getStyleClass().add("dialog-input");
        field.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                onConfirm.accept(field.getText());
            } else if (event.getCode() == KeyCode.ESCAPE) {
                onCancel.run();
            }
        });
        VBox fieldBox = new VBox(FIELD_SPACING, fieldLabel, field);

        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("button-secondary");
        cancel.setOnAction(event -> onCancel.run());
        Button confirm = new Button(confirmLabel);
        confirm.getStyleClass().add("button-primary");
        confirm.setOnAction(event -> onConfirm.accept(field.getText()));
        HBox buttons = new HBox(BUTTON_SPACING, cancel, confirm);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, fieldBox, buttons);
    }

    /**
     * Sets what happens when the user confirms.
     *
     * @param onConfirm receives the text as typed
     */
    public void setOnConfirm(Consumer<String> onConfirm) {
        this.onConfirm = onConfirm;
    }

    /**
     * Sets what happens when the user cancels or closes the dialog.
     *
     * @param onCancel what to do
     */
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /**
     * Fills the field, for example with the current name.
     *
     * @param text the text to start with
     */
    public void setText(String text) {
        field.setText(text);
        field.selectAll();
    }

    /** Moves the keyboard focus to the field. */
    public void focusInput() {
        field.requestFocus();
    }
}
