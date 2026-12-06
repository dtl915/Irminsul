package view;

import java.util.List;
import java.util.function.Consumer;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import view.components.Icons;
import view.components.LoadingIndicator;
import view.components.MarkdownView;
import view.components.MessageBanner;

/**
 * The node detail screen (UC-3; storyboard frames 11 to 13): one concept's
 * title and state, its overview as Markdown with LaTeX, the concepts it
 * builds on and those it leads to, and an input to ask about it. The header
 * offers Mark (or Unmark) as Mastered and a ⋯ menu with the other actions
 * (frame 12). While the overview is being regenerated, a spinner takes its
 * place (frame 13).
 *
 * <p>The conversation itself is its own screen: asking a question here opens
 * it with the question. A chip of an expanded concept opens that concept; a
 * concept not expanded yet is expanded from the graph.
 *
 * <p>The main window chooses the concept with {@link #setNode(String)} before
 * UC-3 runs; this view only ever shows that concept, and never switches
 * screens itself.
 */
public class NodeDetailView extends BorderPane {

    /** The least height of the overview, in pixels. */
    private static final double OVERVIEW_MIN_HEIGHT = 160;
    /** The most width of the panel's content, in pixels. */
    private static final double CONTENT_MAX_WIDTH = 920;
    /** The size of the icons on buttons, in pixels. */
    private static final double BUTTON_ICON_SIZE = 20;
    /** The size of the chat icon in the input, in pixels. */
    private static final double INPUT_ICON_SIZE = 22;
    /** The size of the state icon in the badge, in pixels. */
    private static final double BADGE_ICON_SIZE = 16;
    /** The size of the icon on the mastery button, in pixels. */
    private static final double MASTERY_ICON_SIZE = 18;
    /** The size of the state icons on the relation chips, in pixels. */
    private static final double CHIP_ICON_SIZE = 14;
    /** The space between the title and the state badge. */
    private static final double TITLE_SPACING = 14;
    /** The space between the parts of the header. */
    private static final double HEADER_SPACING = 18;
    /** The width of the labels in front of the relation chips. */
    private static final double ROW_LABEL_WIDTH = 110;
    /** The space between a relation label and its chips. */
    private static final double ROW_SPACING = 16;
    /** The space between the input's parts. */
    private static final double SPACING = 12;
    /** How far below the "more" button its menu opens. */
    private static final double MENU_OFFSET = 6;

    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailVm;
    /** The topic graph's view model, for the node's neighbours. */
    private final TopicViewModel topicVm;
    /** The node actions: expand, regenerate, rename, add a child, delete, toggle mastery. */
    private final ConceptActions actions;
    /** The topic's name, above the title. */
    private final Label breadcrumb = new Label();
    /** The node's title. */
    private final Label title = new Label();
    /** The node's state, as an icon and a word. */
    private final HBox badge = new HBox(6);
    /** Marks the node mastered, or not. */
    private final Button mastery = new Button();
    /** Opens the menu of more actions. */
    private final Button more = new Button();
    /** Shows the node's errors. */
    private final MessageBanner errorBanner = new MessageBanner();
    /** Shows the overview. */
    private final MarkdownView overview = new MarkdownView();
    /** Shown instead of the overview when there is none. */
    private final Label noOverview = new Label("This concept has no overview yet.");
    /** Shown while the overview is being regenerated. */
    private final VBox regenerating = new VBox(new LoadingIndicator(26, "Regenerating the overview…"));
    /** Holds the overview, the no-overview note and the regenerating note. */
    private final StackPane overviewSlot = new StackPane(overview, noOverview, regenerating);
    /** The concepts this one builds on. */
    private final FlowPane buildsOn = new FlowPane(10, 10);
    /** The concepts that build on this one. */
    private final FlowPane leadsTo = new FlowPane(10, 10);
    /** Holds the two lists of related concepts. */
    private final VBox relations = new VBox(12);
    /** Shown while the node is opening. */
    private final VBox opening = new VBox(new LoadingIndicator(26, "Opening…"));
    /** The panel's content. */
    private final VBox body = new VBox(16);
    /** Where the user types a question. */
    private final TextField input = new TextField();
    /** Shows each node detail error once. */
    private final FreshError detailError = new FreshError();
    /** Shows each topic error once. */
    private final FreshError topicError = new FreshError();
    /** Called when the user goes back to the graph. */
    private Runnable onBack = () -> { };
    /** Called when the user opens a related node. */
    private Consumer<String> onOpenNode = openedId -> { };
    /** The id of the node shown, or null if none is. */
    private String nodeId;
    /** The overview last shown, so it isn't loaded again when it hasn't changed. */
    private String shownOverview;
    /** The ⋯ menu now open, so pressing ⋯ again replaces it; null if none. */
    private ContextMenu moreMenu;

    /**
     * Creates the screen and starts listening to its view models.
     *
     * @param nodeDetailVm the node detail's view model
     * @param topicVm      the graph's view model, for the topic's title and
     *                     the errors of Mark as Mastered
     * @param actions      the actions on a concept
     */
    public NodeDetailView(NodeDetailViewModel nodeDetailVm, TopicViewModel topicVm, ConceptActions actions) {
        this.nodeDetailVm = nodeDetailVm;
        this.topicVm = topicVm;
        this.actions = actions;
        getStyleClass().add("node-detail-screen");

        setTop(new VBox(header(), bannerBox()));

        Label heading = new Label("Overview");
        heading.getStyleClass().add("section-heading");
        noOverview.getStyleClass().add("placeholder-text");
        regenerating.getStyleClass().add("regenerating-card");
        regenerating.setAlignment(Pos.CENTER);
        StackPane.setAlignment(noOverview, Pos.TOP_LEFT);
        overviewSlot.setMinHeight(OVERVIEW_MIN_HEIGHT);
        VBox.setVgrow(overviewSlot, Priority.ALWAYS);
        relations.getChildren().addAll(relationRow("Builds on", buildsOn), relationRow("Leads to", leadsTo));
        body.getChildren().addAll(heading, overviewSlot, relations);
        body.getStyleClass().add("detail-body");
        body.setMaxWidth(CONTENT_MAX_WIDTH);
        opening.setAlignment(Pos.CENTER);
        StackPane center = new StackPane(body, opening);
        center.getStyleClass().add("detail-center");
        StackPane.setAlignment(body, Pos.TOP_CENTER);
        setCenter(center);
        setBottom(askPill());

        errorBanner.setOnClose(errorBanner::hide);
        visibleProperty().addListener((observable, was, now) -> {
            if (!now) {
                errorBanner.hide();
            }
        });
        actions.addListener(new ConceptActions.Listener() {
            @Override
            public void actionStarted() {
                detailError.forget();
                topicError.forget();
                errorBanner.hide();
            }

            @Override
            public void busyChanged() {
                render();
            }
        });
        nodeDetailVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onNodeDetailChanged((NodeDetailViewState) event.getNewValue())));
        topicVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onTopicChanged((TopicViewState) event.getNewValue())));
        render();
    }

    /**
     * Chooses the concept shown, before UC-3 opens it. Until its details
     * arrive, the screen shows that it is opening.
     *
     * @param newNodeId the concept's id
     */
    public void setNode(String newNodeId) {
        nodeId = newNodeId;
        input.clear();
        errorBanner.hide();
        detailError.forget();
        render();
    }

    /**
     * Sets what the back button does.
     *
     * @param onBack what to do, such as showing the graph
     */
    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    /**
     * Sets what happens when the chip of an expanded concept is clicked.
     *
     * @param onOpenNode receives the concept's id
     */
    public void setOnOpenNode(Consumer<String> onOpenNode) {
        this.onOpenNode = onOpenNode;
    }

    /**
     * Builds the header: the back button, the breadcrumb, the title with its state
     * badge, and the mastery and action buttons.
     *
     * @return the header
     */
    private Node header() {
        Button back = new Button();
        back.getStyleClass().add("back-button");
        back.setGraphic(Icons.icon(Icons.Shape.BACK, BUTTON_ICON_SIZE));
        back.setOnAction(event -> onBack.run());

        breadcrumb.getStyleClass().add("screen-eyebrow");
        title.getStyleClass().add("screen-title");
        title.setMinWidth(0);
        badge.getStyleClass().add("state-badge");
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.setMinWidth(Region.USE_PREF_SIZE);
        HBox titleRow = new HBox(TITLE_SPACING, title, badge);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        VBox titles = new VBox(2, breadcrumb, titleRow);
        titles.setMinWidth(0);
        HBox.setHgrow(titles, Priority.ALWAYS);

        mastery.getStyleClass().addAll("button-secondary", "mastery-button");
        mastery.setMinWidth(Region.USE_PREF_SIZE);
        mastery.setOnAction(event -> {
            if (nodeId != null) {
                actions.toggleMastery(nodeId);
            }
        });
        more.getStyleClass().add("more-button");
        more.setGraphic(Icons.icon(Icons.Shape.MORE, BUTTON_ICON_SIZE));
        more.setTooltip(new Tooltip("More actions"));
        more.setOnAction(event -> showMoreMenu());

        HBox header = new HBox(HEADER_SPACING, back, titles, mastery, more);
        header.getStyleClass().add("screen-header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /**
     * Wraps the error banner so it takes no space while it is hidden.
     *
     * @return the banner's container
     */
    private Node bannerBox() {
        StackPane box = new StackPane(errorBanner);
        box.getStyleClass().add("graph-banner-area");
        box.visibleProperty().bind(errorBanner.visibleProperty());
        box.managedProperty().bind(errorBanner.managedProperty());
        return box;
    }

    private static Node relationRow(String label, FlowPane chips) {
        Label name = new Label(label);
        name.getStyleClass().add("relation-label");
        name.setMinWidth(ROW_LABEL_WIDTH);
        HBox.setHgrow(chips, Priority.ALWAYS);
        HBox row = new HBox(ROW_SPACING, name, chips);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }

    /**
     * Builds the question box at the bottom; Enter or the send button asks the question.
     *
     * @return the box
     */
    private Node askPill() {
        input.getStyleClass().add("ask-input");
        input.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                ask();
            }
        });
        HBox.setHgrow(input, Priority.ALWAYS);
        Button send = new Button();
        send.getStyleClass().add("send-button");
        send.setGraphic(Icons.icon(Icons.Shape.SEND, BUTTON_ICON_SIZE));
        send.setOnAction(event -> ask());
        HBox pill = new HBox(SPACING, Icons.icon(Icons.Shape.CHAT, INPUT_ICON_SIZE), input, send);
        pill.getStyleClass().add("input-pill");
        pill.setAlignment(Pos.CENTER_LEFT);
        pill.setMaxWidth(CONTENT_MAX_WIDTH);
        StackPane bottom = new StackPane(pill);
        bottom.getStyleClass().add("detail-bottom");
        return bottom;
    }

    /** Opens the conversation with the typed question; an empty input does nothing. */
    private void ask() {
        NodeDto node = shownNode();
        if (node == null || input.getText().isBlank()) {
            return;
        }
        String question = input.getText();
        input.clear();
        actions.askQuestion(node.nodeId(), question);
    }

    /** Shows the ⋯ menu (frame 12) under its button. */
    private void showMoreMenu() {
        NodeDto node = shownNode();
        if (node == null) {
            return;
        }
        TopicDto topic = topicVm.getState().topic();
        boolean isRoot = topic != null && node.nodeId().equals(topic.rootNodeId());
        MenuItem regenerate = GraphView.item("Regenerate Overview", Icons.Shape.REFRESH,
                () -> actions.regenerate(node.nodeId()));
        regenerate.setDisable(!node.expanded() || actions.isRegenerating(node.nodeId()));
        MenuItem rename = GraphView.item("Rename", Icons.Shape.PENCIL, () -> actions.rename(node));
        MenuItem addChild = GraphView.item("Add Child Concept", Icons.Shape.CHILD, () -> actions.addChild(node));
        MenuItem ask = GraphView.item("Ask a Question", Icons.Shape.CHAT,
                () -> actions.openConversation(node.nodeId()));
        MenuItem delete = GraphView.item("Delete", Icons.Shape.TRASH, () -> actions.delete(node.nodeId()));
        delete.getStyleClass().add("danger");
        delete.setDisable(isRoot);
        if (moreMenu != null) {
            moreMenu.hide();
        }
        moreMenu = new ContextMenu(regenerate, rename, addChild, ask, new SeparatorMenuItem(), delete);
        moreMenu.getStyleClass().add("concept-menu");
        moreMenu.show(more, Side.BOTTOM, 0, MENU_OFFSET);
    }

    /**
     * Shows a node detail error if this screen is the one shown, then redraws.
     *
     * @param state the node detail's new state
     */
    private void onNodeDetailChanged(NodeDetailViewState state) {
        if (detailError.isNew(state, state.errorMessage()) && isVisible()) {
            errorBanner.show(MessageBanner.Kind.ERROR, state.errorMessage());
        }
        render();
    }

    /**
     * Shows a topic error if this screen is the one shown, then redraws.
     *
     * @param state the topic's new state
     */
    private void onTopicChanged(TopicViewState state) {
        if (topicError.isNew(state, state.errorMessage()) && isVisible()) {
            errorBanner.show(MessageBanner.Kind.ERROR, state.errorMessage());
        }
        render();
    }

    /**
     * Returns the concept shown: the view model's opened concept, if it is
     * the one chosen.
     *
     * @return the concept, or null while it is opening
     */
    private NodeDto shownNode() {
        NodeDetailViewState state = nodeDetailVm.getState();
        NodeDto node = state.openedNode();
        return node != null && node.nodeId().equals(nodeId) ? node : null;
    }

    /** Redraws the screen from the view models. */
    private void render() {
        NodeDto node = shownNode();
        TopicDto topic = topicVm.getState().topic();
        NodeDto root = topic == null ? null : topic.nodes().stream()
                .filter(n -> n.nodeId().equals(topic.rootNodeId())).findFirst().orElse(null);
        breadcrumb.setText(root == null ? "" : root.title());

        boolean loaded = node != null;
        body.setVisible(loaded);
        opening.setVisible(!loaded && nodeId != null && nodeDetailVm.getState().errorMessage() == null);
        mastery.setDisable(!loaded);
        more.setDisable(!loaded);
        input.setDisable(!loaded);
        if (!loaded) {
            title.setText("");
            badge.getChildren().clear();
            input.setPromptText("");
            return;
        }

        title.setText(node.title());
        Node stateIcon = Icons.state(node.state(), BADGE_ICON_SIZE);
        badge.getChildren().setAll(stateIcon, new Label(GraphView.stateName(node)));
        badge.getStyleClass().removeIf(style -> style.startsWith("badge-"));
        badge.getStyleClass().add("badge-" + node.state().toLowerCase());
        boolean mastered = "MASTERED".equals(node.state());
        mastery.setText(mastered ? "Unmark as Mastered" : "Mark as Mastered");
        mastery.setGraphic(Icons.icon(Icons.Shape.CHECK, MASTERY_ICON_SIZE));
        input.setPromptText("Ask a follow-up question about " + node.title());

        boolean busy = actions.isRegenerating(node.nodeId());
        String text = node.overview();
        boolean hasOverview = text != null && !text.isBlank();
        regenerating.setVisible(busy);
        overview.setVisible(!busy && hasOverview);
        noOverview.setVisible(!busy && !hasOverview);
        if (hasOverview && !text.equals(shownOverview)) {
            shownOverview = text;
            overview.showMarkdown(text);
        }

        NodeDetailViewState state = nodeDetailVm.getState();
        fillChips(buildsOn, state.openedPrereqs(), "Nothing yet");
        fillChips(leadsTo, state.openedChildren(), "Nothing yet");
    }

    /**
     * Fills a row with one chip per concept. A concept that has been expanded opens
     * its detail when clicked; one that hasn't is dimmed and says to expand it
     * on the graph first.
     *
     * @param pane      the row to fill; its old chips are removed
     * @param nodes     the concepts to show
     * @param emptyText what to show when there are none
     */
    private void fillChips(FlowPane pane, List<NodeDto> nodes, String emptyText) {
        pane.getChildren().clear();
        if (nodes.isEmpty()) {
            Label empty = new Label(emptyText);
            empty.getStyleClass().add("relation-empty");
            pane.getChildren().add(empty);
            return;
        }
        for (NodeDto node : nodes) {
            Button chip = new Button(node.title(), Icons.state(node.state(), CHIP_ICON_SIZE));
            chip.getStyleClass().addAll("concept-chip", "state-" + node.state().toLowerCase());
            if (node.expanded()) {
                chip.setTooltip(new Tooltip("Open “" + node.title() + "”"));
                chip.setOnAction(event -> onOpenNode.accept(node.nodeId()));
            } else {
                chip.getStyleClass().add("unexpanded");
                chip.setTooltip(new Tooltip("Not expanded yet: click it on the graph to expand it"));
            }
            pane.getChildren().add(chip);
        }
    }
}
