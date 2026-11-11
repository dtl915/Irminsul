package app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * JavaFX App
 */
public class IrminsulApp extends Application {

    @Override
    public void start(Stage stage) {

        var label = new Label("Irminsul");
        var scene = new Scene(new StackPane(label), 640, 480);
        stage.setScene(scene);
        stage.setTitle("Irminsul");
        stage.show();
    }
}