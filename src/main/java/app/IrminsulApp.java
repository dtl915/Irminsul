package app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** JavaFX application entry point. Shows the main window. */
public class IrminsulApp extends Application {

    /**
     * Creates the main scene and shows the window.
     *
     * @param stage the primary stage supplied by JavaFX
     */
    @Override
    public void start(Stage stage) {

        var label = new Label("Irminsul");
        var scene = new Scene(new StackPane(label), 640, 480);
        stage.setScene(scene);
        stage.setTitle("Irminsul");
        stage.show();
    }
}