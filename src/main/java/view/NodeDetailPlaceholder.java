package view;

import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import view.components.Icons;
import view.components.MarkdownView;

/**
 * PLACEHOLDER for the node detail screen, which a teammate builds (storyboard
 * frames 11 to 13 and 15, without the conversation, which has its own
 * screen). Replace this class; keep the back button's hook, which the main
 * window uses to return to the graph. Until then it shows the opened
 * concept's title and overview, so the screens around it can be tried.
 */
public class NodeDetailPlaceholder extends BorderPane {

    private final Label title = new Label();
    private final Label error = new Label();
    private final MarkdownView overview = new MarkdownView();
    private Runnable onBack = () -> { };

    /**
     * Creates the placeholder and starts listening to the node detail view model.
     *
     * @param nodeDetailVm the node detail view model
     */
    public NodeDetailPlaceholder(NodeDetailViewModel nodeDetailVm) {
        getStyleClass().add("node-detail-placeholder");

        Button back = new Button();
        back.getStyleClass().add("back-button");
        back.setGraphic(Icons.icon(Icons.Shape.BACK, 20));
        back.setOnAction(event -> onBack.run());
        Label eyebrow = new Label("Node detail — placeholder");
        eyebrow.getStyleClass().add("screen-eyebrow");
        title.getStyleClass().add("screen-title");
        HBox header = new HBox(18, back, new VBox(2, eyebrow, title));
        header.getStyleClass().add("screen-header");
        header.setAlignment(Pos.CENTER_LEFT);
        setTop(header);

        error.getStyleClass().add("placeholder-text");
        VBox body = new VBox(12, error, overview);
        body.setPadding(new Insets(24, 32, 24, 32));
        VBox.setVgrow(overview, Priority.ALWAYS);
        setCenter(body);

        nodeDetailVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> show((NodeDetailViewState) event.getNewValue())));
    }

    /**
     * Sets what the back button does.
     *
     * @param onBack what to do, such as showing the graph
     */
    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    private void show(NodeDetailViewState state) {
        if (state.openedNode() == null) {
            title.setText("");
            overview.showHtml("");
        } else {
            title.setText(state.openedNode().title());
            overview.showMarkdown(state.openedNode().overview());
        }
        error.setText(state.errorMessage() == null ? "" : state.errorMessage());
    }
}
