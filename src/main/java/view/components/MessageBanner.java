package view.components;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * A banner across the top of a region: an error or a success message, an
 * optional action button (such as "Open Settings") and a close button. It is
 * hidden until {@link #show} is called, and takes no space while hidden.
 */
public class MessageBanner extends HBox {

    /** What the banner reports. */
    public enum Kind {
        /** Something went wrong: red. */
        ERROR,
        /** Something worked: green. */
        SUCCESS
    }

    private final HBox iconSlot = new HBox();
    private final Label message = new Label();
    private final Button action = new Button();
    private final Button close = new Button();
    private Runnable onClose = this::hide;

    /** Creates a hidden banner. */
    public MessageBanner() {
        getStyleClass().add("banner");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(12);

        iconSlot.setAlignment(Pos.CENTER);
        message.getStyleClass().add("banner-text");
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(message, Priority.ALWAYS);

        action.getStyleClass().add("banner-action");
        close.getStyleClass().addAll("icon-button", "banner-close");
        close.setGraphic(Icons.icon(Icons.Shape.CLOSE, 16));
        close.setOnAction(event -> onClose.run());

        getChildren().addAll(iconSlot, message, action, close);
        hide();
    }

    /**
     * Shows the banner with a message and no action button.
     *
     * @param kind    error or success
     * @param text    the message
     */
    public void show(Kind kind, String text) {
        show(kind, text, null, null);
    }

    /**
     * Shows the banner with a message and an action button.
     *
     * @param kind        error or success
     * @param text        the message
     * @param actionLabel the button's label, or null for no button
     * @param onAction    what the button does, or null for no button
     */
    public void show(Kind kind, String text, String actionLabel, Runnable onAction) {
        getStyleClass().removeAll("banner-error", "banner-success");
        getStyleClass().add(kind == Kind.ERROR ? "banner-error" : "banner-success");
        Icons.Shape shape = kind == Kind.ERROR ? Icons.Shape.ALERT : Icons.Shape.CHECK;
        iconSlot.getChildren().setAll(Icons.icon(shape, 20));
        message.setText(text);

        boolean hasAction = actionLabel != null && onAction != null;
        action.setText(hasAction ? actionLabel : "");
        action.setOnAction(hasAction ? event -> onAction.run() : null);
        action.setVisible(hasAction);
        action.setManaged(hasAction);

        setVisible(true);
        setManaged(true);
    }

    /** Hides the banner; it takes no space while hidden. */
    public final void hide() {
        setVisible(false);
        setManaged(false);
    }

    /**
     * Tells whether the banner is shown.
     *
     * @return true if it is visible
     */
    public boolean isShowing() {
        return isVisible();
    }

    /**
     * Sets what the close button does. By default it hides the banner.
     *
     * @param onClose what to do when the user closes the banner
     */
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    /**
     * Returns the message shown, for tests and for owners that compare it.
     *
     * @return the message
     */
    public String getText() {
        return message.getText();
    }
}
