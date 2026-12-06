package view.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/**
 * A spinner, optionally followed by a short text such as "Thinking…". It can
 * be placed in any region; it shows indefinite progress only.
 */
public class LoadingIndicator extends HBox {

    /** The space between the spinner and the text. */
    private static final double SPACING = 10;

    /** Says what is loading. */
    private final Label text = new Label();

    /**
     * Creates a spinner with no text.
     *
     * @param size the spinner's width and height, in pixels
     */
    public LoadingIndicator(double size) {
        this(size, null);
    }

    /**
     * Creates a spinner followed by a text.
     *
     * @param size    the spinner's width and height, in pixels
     * @param message the text, or null for none
     */
    public LoadingIndicator(double size, String message) {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(size, size);
        spinner.setMaxSize(size, size);
        getStyleClass().add("loading-indicator");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(SPACING);
        setMaxWidth(Region.USE_PREF_SIZE);
        getChildren().add(spinner);
        setText(message);
        getChildren().add(text);
    }

    /**
     * Changes the text shown after the spinner.
     *
     * @param message the text, or null for none
     */
    public final void setText(String message) {
        text.setText(message == null ? "" : message);
        text.setVisible(message != null);
        text.setManaged(message != null);
    }
}
