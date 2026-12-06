package app;

import javafx.application.Application;

/** Launches the Irminsul application. */
public final class Main {

    private Main() {
    }

    /**
     * Starts the JavaFX runtime.
     *
     * @param args command-line arguments, passed on to JavaFX
     */
    public static void main(String[] args) {
        Application.launch(IrminsulApp.class, args);
    }
}
