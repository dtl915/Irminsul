package view;

import java.util.function.Consumer;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/**
 * PLACEHOLDER for the graph screen, which a teammate builds (storyboard frames
 * 06 to 10 and 16). Replace this class; keep the two hooks it shows the main
 * window needs from the graph:
 * <ul>
 * <li>clicking an expanded concept calls the open-node hook, so the main
 * window shows its detail page;</li>
 * <li>the node's right-click "Ask a Question" calls the ask-question hook, so
 * the main window shows its conversation.</li>
 * </ul>
 * Until then it lists the topic's concepts as plain chips with those two
 * actions, so the screens around it can be tried.
 */
public class GraphPlaceholder extends VBox {

    private final FlowPane nodes = new FlowPane(10, 10);
    private Consumer<String> onOpenNode = nodeId -> { };
    private Consumer<String> onAskQuestion = nodeId -> { };

    /**
     * Creates the placeholder and starts listening to the graph's view model.
     *
     * @param topicVm the graph's view model
     */
    public GraphPlaceholder(TopicViewModel topicVm) {
        getStyleClass().add("graph-placeholder");
        setSpacing(16);
        setPadding(new Insets(32));

        Label heading = new Label("Graph — placeholder");
        heading.getStyleClass().add("placeholder-title");
        Label note = new Label("The concept graph is built by a teammate and replaces this screen. "
                + "Click a concept to open it; right-click it to ask a question.");
        note.getStyleClass().add("placeholder-text");
        note.setWrapText(true);
        VBox box = new VBox(12, heading, note, nodes);
        box.getStyleClass().add("placeholder-box");
        getChildren().add(box);

        topicVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> showNodes((TopicViewState) event.getNewValue())));
    }

    /**
     * Sets what happens when a concept is clicked.
     *
     * @param onOpenNode receives the concept's id
     */
    public void setOnOpenNode(Consumer<String> onOpenNode) {
        this.onOpenNode = onOpenNode;
    }

    /**
     * Sets what happens when "Ask a Question" is chosen on a concept.
     *
     * @param onAskQuestion receives the concept's id
     */
    public void setOnAskQuestion(Consumer<String> onAskQuestion) {
        this.onAskQuestion = onAskQuestion;
    }

    private void showNodes(TopicViewState state) {
        nodes.getChildren().clear();
        TopicDto topic = state.topic();
        if (topic == null) {
            return;
        }
        for (NodeDto node : topic.nodes()) {
            Label chip = new Label(node.title() + "  ·  " + node.state());
            chip.getStyleClass().add("placeholder-node");
            MenuItem ask = new MenuItem("Ask a Question");
            ask.setOnAction(event -> onAskQuestion.accept(node.nodeId()));
            ContextMenu menu = new ContextMenu(ask);
            chip.setOnContextMenuRequested(event -> menu.show(chip, event.getScreenX(), event.getScreenY()));
            chip.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY) {
                    onOpenNode.accept(node.nodeId());
                }
            });
            nodes.getChildren().add(chip);
        }
    }
}
