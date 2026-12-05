package interface_adapter.view_model;

/**
 * Which screen is shown. Presenters set it; the main window listens and
 * switches.
 */
public class ViewManagerModel extends ViewModel<String> {

    public static final String LAUNCHER = "launcher";
    public static final String GRAPH = "graph";
    public static final String SETTINGS = "settings";

    /** Creates the view manager, starting on the launcher view. */
    public ViewManagerModel() {
        super("view_manager", LAUNCHER);
    }
}
