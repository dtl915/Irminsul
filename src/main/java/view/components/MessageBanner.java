package view.components;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

/**
 * A banner across the top of a region: an error or a success message, an
 * optional action button (such as "Open Settings") and a close button. It is
 * hidden until {@link #show} is called, and takes no space while hidden.
 * A success message fades out after {@link #SUCCESS_TIME} and then closes
 * itself, as if its close button were pressed; an error stays until the user
 * closes it.
 */
public class MessageBanner extends HBox {

    /** The space between the banner's parts. */
    private static final double SPACING = 12;
    /** The size of the close icon, in pixels. */
    private static final double CLOSE_ICON_SIZE = 16;
    /** The size of the banner's icon, in pixels. */
    private static final double ICON_SIZE = 20;

    /** What the banner reports. */
    public enum Kind {
        /** Something went wrong: red. */
        ERROR,
        /** Something worked: green. */
        SUCCESS,
        /** Something worked only in part, such as a change that wasn't saved: amber. */
        WARNING
    }

    /** How long a success message stays before it starts to fade out. */
    public static final Duration SUCCESS_TIME = Duration.seconds(5);
    /** How long a success message takes to fade out. */
    private static final Duration FADE_TIME = Duration.millis(400);

    /** Holds the banner's icon. */
    private final HBox iconSlot = new HBox();
    /** The message. */
    private final Label message = new Label();
    /** An optional action, such as Retry or Open Settings. */
    private final Button action = new Button();
    /** Closes the banner. */
    private final Button close = new Button();
    /** Shows a success message for a while, then fades it out. */
    private final SequentialTransition autoClose = new SequentialTransition(new PauseTransition(SUCCESS_TIME),
            fadeOut());
    /** Called when the banner is closed. */
    private Runnable onClose = this::hide;

    /** Creates a hidden banner. */
    public MessageBanner() {
        getStyleClass().add("banner");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(SPACING);

        iconSlot.setAlignment(Pos.CENTER);
        message.getStyleClass().add("banner-text");
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(message, Priority.ALWAYS);

        action.getStyleClass().add("banner-action");
        close.getStyleClass().addAll("icon-button", "banner-close");
        close.setGraphic(Icons.icon(Icons.Shape.CLOSE, CLOSE_ICON_SIZE));
        close.setOnAction(event -> onClose.run());

        getChildren().addAll(iconSlot, message, action, close);
        autoClose.setOnFinished(event -> onClose.run());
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
     * @param kind        error, success or warning
     * @param text        the message
     * @param actionLabel the button's label, or null for no button
     * @param onAction    what the button does, or null for no button
     */
    public void show(Kind kind, String text, String actionLabel, Runnable onAction) {
        getStyleClass().removeAll("banner-error", "banner-success", "banner-warning");
        getStyleClass().add(styleClassOf(kind));
        iconSlot.getChildren().setAll(Icons.icon(shapeOf(kind), ICON_SIZE));
        message.setText(text);

        boolean hasAction = actionLabel != null && onAction != null;
        action.setText(hasAction ? actionLabel : "");
        action.setOnAction(hasAction ? event -> onAction.run() : null);
        action.setVisible(hasAction);
        action.setManaged(hasAction);

        setVisible(true);
        setManaged(true);
        autoClose.stop();
        setOpacity(1);
        if (kind == Kind.SUCCESS) {
            autoClose.playFromStart();
        }
    }

    /** Hides the banner; it takes no space while hidden. */
    public final void hide() {
        autoClose.stop();
        setVisible(false);
        setManaged(false);
        setOpacity(1);
    }

    /**
     * Returns the style class that colours a banner of this kind.
     *
     * @param kind the banner's kind
     * @return its style class
     */
    private static String styleClassOf(Kind kind) {
        return switch (kind) {
            case ERROR -> "banner-error";
            case SUCCESS -> "banner-success";
            case WARNING -> "banner-warning";
        };
    }

    /**
     * Returns the icon of a banner of this kind.
     *
     * @param kind the banner's kind
     * @return its icon's shape
     */
    private static Icons.Shape shapeOf(Kind kind) {
        return switch (kind) {
            case ERROR -> Icons.Shape.ALERT;
            case SUCCESS -> Icons.Shape.CHECK;
            case WARNING -> Icons.Shape.WARNING;
        };
    }

    /**
     * Builds the fade that ends a success message.
     *
     * @return the fade, not yet started
     */
    private FadeTransition fadeOut() {
        FadeTransition fade = new FadeTransition(FADE_TIME, this);
        fade.setFromValue(1);
        fade.setToValue(0);
        return fade;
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
