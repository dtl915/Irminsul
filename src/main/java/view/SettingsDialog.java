package view;

import interface_adapter.settings.SettingsController;
import interface_adapter.view_model.settings.SettingsViewModel;
import interface_adapter.view_model.settings.SettingsViewState;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import view.components.Icons;
import view.components.MessageBanner;

/**
 * The settings dialog (UC-11; storyboard frames 03 and 04), shown over the
 * current screen by the main window. Opening it asks for the current settings;
 * saving sends what was typed to {@link SettingsController}.
 *
 * <p>The saved API key is never shown: when one is saved, the key field shows
 * masked dots as its prompt only, and a blank key keeps the saved one. After a
 * confirmed save the dialog closes and clears the key field; after an error it
 * stays open, keeps what was typed and shows the error.
 */
public class SettingsDialog extends VBox {

    /** Help text under the key field (frame 03). */
    static final String KEY_HELP = "Stored in your system keychain. Irminsul never shows a saved key again; "
            + "leave this blank later to keep the current key.";
    static final String KEY_SAVED = "API key saved – leave blank to keep";
    static final String NO_KEY = "No API key saved";
    private static final String MASK = "•".repeat(16);

    private final SettingsController settingsController;
    private final TextField baseUrl = new TextField();
    private final TextField modelName = new TextField();
    private final PasswordField apiKey = new PasswordField();
    private final Label keyStatus = new Label();
    private final MessageBanner errorBanner = new MessageBanner();
    private Runnable onSaved = () -> { };
    private Runnable onClose = () -> { };
    private boolean open;

    /**
     * Creates the dialog and starts listening to the settings view model.
     *
     * @param settingsVm         the settings view model
     * @param settingsController loads and saves the settings
     */
    public SettingsDialog(SettingsViewModel settingsVm, SettingsController settingsController) {
        this.settingsController = settingsController;
        getStyleClass().addAll("dialog", "settings-dialog");
        setSpacing(18);
        setMaxWidth(Region.USE_PREF_SIZE);
        setMaxHeight(Region.USE_PREF_SIZE);
        setPrefWidth(620);

        Label title = new Label("Settings");
        title.getStyleClass().add("dialog-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button();
        close.getStyleClass().add("icon-button");
        close.setGraphic(Icons.icon(Icons.Shape.CLOSE, 20));
        close.setOnAction(event -> close());
        HBox header = new HBox(12, Icons.icon(Icons.Shape.GEAR, 24), title, spacer, close);
        header.getStyleClass().add("dialog-title-row");
        header.setAlignment(Pos.CENTER_LEFT);

        baseUrl.setPromptText("https://api.openai.com/v1");
        modelName.setPromptText("gpt-4o-mini");
        Label help = new Label(KEY_HELP);
        help.getStyleClass().add("help-text");
        help.setWrapText(true);
        keyStatus.getStyleClass().add("key-status");
        VBox keyBox = new VBox(6, label("API key"), apiKey, keyStatus, help);

        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("button-secondary");
        cancel.setCancelButton(true);
        cancel.setOnAction(event -> close());
        Button save = new Button("Save Settings");
        save.getStyleClass().add("button-primary");
        save.setDefaultButton(true);
        save.setOnAction(event -> settingsController.execute(baseUrl.getText(), modelName.getText(),
                apiKey.getText()));
        HBox buttons = new HBox(12, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, errorBanner, new VBox(6, label("Base URL"), baseUrl),
                new VBox(6, label("Model name"), modelName), keyBox, buttons);

        settingsVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onStateChanged((SettingsViewState) event.getNewValue())));
    }

    /** Opens the dialog: clears the form and asks for the current settings. */
    public void open() {
        open = true;
        errorBanner.hide();
        apiKey.clear();
        settingsController.loadCurrent();
    }

    /**
     * Sets what happens after a confirmed save, once the dialog has closed.
     *
     * @param onSaved what to do, such as showing "Settings saved"
     */
    public void setOnSaved(Runnable onSaved) {
        this.onSaved = onSaved;
    }

    /**
     * Sets what happens when the dialog closes, for any reason.
     *
     * @param onClose what to do, such as removing the dialog from the screen
     */
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    /** Moves the keyboard focus to the first field. */
    public void focusInput() {
        baseUrl.requestFocus();
    }

    /**
     * Shows the result of loading or saving, while the dialog is open.
     *
     * @param state the new settings state
     */
    private void onStateChanged(SettingsViewState state) {
        if (!open) {
            return;
        }
        if (state.saveConfirmed()) {
            apiKey.clear();
            close();
            onSaved.run();
            return;
        }
        if (state.errorMessage() != null) {
            errorBanner.show(MessageBanner.Kind.ERROR, state.errorMessage());
            showKeyStatus(state.hasApiKey());
            return;
        }
        errorBanner.hide();
        baseUrl.setText(state.baseUrl());
        modelName.setText(state.modelName());
        showKeyStatus(state.hasApiKey());
    }

    /**
     * Shows whether an API key is saved, by masking the key field and updating the label.
     *
     * @param hasApiKey true if a key is saved
     */
    private void showKeyStatus(boolean hasApiKey) {
        apiKey.setPromptText(hasApiKey ? MASK : "");
        keyStatus.setText(hasApiKey ? KEY_SAVED : NO_KEY);
    }

    /** Marks the dialog closed and tells the window to remove it. */
    private void close() {
        open = false;
        onClose.run();
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }
}
