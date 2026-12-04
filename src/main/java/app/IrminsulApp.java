package app;

import interface_adapter.startup.StartupController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** JavaFX application entry point. Builds the app, starts it and shuts it down on close. */
public class IrminsulApp extends Application {

    /** The app's stylesheet, on the classpath. */
    private static final String STYLESHEET = "/view/irminsul.css";

    private AppBuilder app;
    private StartupController startupController;

    /**
     * Builds every object, shows the main window, then starts the workspace
     * (UC-14), whose result the window shows.
     *
     * @param stage the primary stage supplied by JavaFX
     */
    @Override
    public void start(Stage stage) {
        app = new AppBuilder()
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
                .addStartupView()
                .addSettingsView()
                .addConversationView()
                .addGraphView()
                .addNodeDetailView()
                .addMainWindow(this::shutdown)
                .build();
        startupController = app.getStartupController();

        Scene scene = new Scene(app.getMainWindow(), 1280, 800);
        scene.getStylesheets().add(IrminsulApp.class.getResource(STYLESHEET).toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Irminsul");
        stage.setMinWidth(960);
        stage.setMinHeight(640);
        stage.setOnCloseRequest(event -> shutdown());
        stage.show();

        app.start();
    }

    /**
     * Shuts the app down: stops the use-case thread, releases the instance
     * lock and exits JavaFX. Each step runs even if an earlier one fails.
     */
    private void shutdown() {
        try {
            app.shutdown();
        } catch (RuntimeException e) {
            System.err.println("Couldn't stop the use-case thread: " + e.getMessage());
        }
        try {
            startupController.shutdown();
        } catch (RuntimeException e) {
            System.err.println("Couldn't release the instance lock: " + e.getMessage());
        }
        try {
            Platform.exit();
        } catch (RuntimeException e) {
            System.err.println("Couldn't exit JavaFX: " + e.getMessage());
        }
    }
}
