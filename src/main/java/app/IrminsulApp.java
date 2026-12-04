package app;

import interface_adapter.startup.StartupController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** JavaFX application entry point. Builds the app, starts it and shuts it down on close. */
public class IrminsulApp extends Application {

    private StartupController startupController;

    /**
     * Builds every object, starts the workspace (UC-14) and shows the window.
     *
     * @param stage the primary stage supplied by JavaFX
     */
    @Override
    public void start(Stage stage) {
        AppBuilder app = new AppBuilder()
                .addStartupUseCase()
                .addSettingsUseCase()
                .addCreateTopicUseCase()
                .addExpandNodeUseCase()
                .addOpenNodeUseCase()
                .addRegenerateOverviewUseCase()
                .addRenameNodeUseCase()
                .addAddChildNodeUseCase()
                .addDeleteNodeUseCase()
                .addToggleMasteryUseCase()
                .addOpenConversationUseCase()
                .addAskQuestionUseCase()
                .addLoadTopicUseCase()
                .build();
        startupController = app.getStartupController();
        startupController.start();

        // TODO: show the main window once it exists
        var label = new Label("Irminsul");
        var scene = new Scene(new StackPane(label), 640, 480);
        stage.setScene(scene);
        stage.setTitle("Irminsul");
        stage.setOnCloseRequest(event -> shutdown());
        stage.show();
    }

    /**
     * Shuts the app down. Each step runs even if an earlier one fails.
     */
    private void shutdown() {
        // TODO: stop the use-case executor here
        try {
            startupController.shutdown();
        } catch (RuntimeException e) {
            System.err.println("Couldn't release the instance lock: " + e.getMessage());
        }
        try {
            // TODO: close the shared Connection once AppBuilder opens it
        } catch (RuntimeException e) {
            System.err.println("Couldn't close the database: " + e.getMessage());
        }
        try {
            Platform.exit();
        } catch (RuntimeException e) {
            System.err.println("Couldn't exit JavaFX: " + e.getMessage());
        }
    }
}
