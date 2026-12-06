package view;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.util.Duration;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import view.components.GraphLayout;
import view.components.Icons;
import view.components.MessageBanner;

/**
 * The graph screen (storyboard frames 06 to 10, 16 and 18): the topic's
 * concepts as cards in rows, each below the concepts it builds on, joined by
 * arrows. A dashed card isn't expanded yet: clicking it expands it. Clicking
 * an expanded card opens its detail page. Right-clicking a card offers the
 * other actions (frame 08). The graph can be dragged, and zoomed with the
 * buttons or Ctrl and the mouse wheel; it fits the window when a topic opens
 * and when it grows.
 *
 * <p>Errors from the graph's and the node detail's view models show in a
 * banner under the header; a failed expansion offers Retry (frame 18).
 */
public class GraphView extends BorderPane {

    /** The hint under the graph's title. */
    static final String HINT = "Click a dashed concept to expand it · click an expanded concept to open it"
            + " · right-click for more";
    /** The width of a card, in pixels. */
    static final double CARD_WIDTH = 200;
    /** The height of a card, in pixels. */
    static final double CARD_HEIGHT = 70;
    /** The width of the root's card, in pixels. */
    static final double ROOT_WIDTH = 250;
    /** The height of the root's card, in pixels. */
    static final double ROOT_HEIGHT = 80;
    /** The space inside a card around its icon and text. */
    private static final double CARD_PADDING = 12;
    /** The space between a card's icon and its text. */
    private static final double ICON_GAP = 10;
    /** The vertical distance between two rows of cards. */
    private static final double ROW_HEIGHT = 150;
    /** The least space between two cards in a row. */
    private static final double GAP = 22;
    /** The space around the graph when it is fitted to the window. */
    private static final double FIT_MARGIN = 48;
    /** The smallest zoom. */
    private static final double MIN_SCALE = 0.25;
    /** Fitting on its own never shrinks the cards below this, so they stay readable. */
    private static final double AUTO_FIT_MIN_SCALE = 0.75;
    /** How long a card takes to grow or shrink when the mouse enters or leaves it. */
    private static final Duration GROW_TIME = Duration.millis(120);
    /** The largest zoom. */
    private static final double MAX_SCALE = 2.0;
    /** How much one zoom step multiplies or divides the scale by. */
    private static final double ZOOM_STEP = 1.2;
    /** The length of an arrow head. */
    private static final double ARROW_LENGTH = 9;
    /** Half the width of an arrow head. */
    private static final double ARROW_HALF_WIDTH = 5.5;
    /** Index of the left edge in a bounds array. */
    private static final int LEFT = 0;
    /** Index of the top edge in a bounds array. */
    private static final int TOP = 1;
    /** Index of the right edge in a bounds array. */
    private static final int RIGHT = 2;
    /** Index of the bottom edge in a bounds array. */
    private static final int BOTTOM = 3;
    /** The space between the graph's title and its hint. */
    private static final double HEADER_SPACING = 4;
    /** Space between the canvas edges and the zoom controls and legend. */
    private static final double OVERLAY_MARGIN = 20;
    /** The size of the root card's icon, in pixels. */
    private static final double ROOT_ICON_SIZE = 26;
    /** The size of a card's icon, in pixels. */
    private static final double CARD_ICON_SIZE = 22;
    /** The most height the root's title may take before it is cut. */
    private static final double ROOT_TITLE_MAX_HEIGHT = 50;
    /** The most height a card's title may take before it is cut. */
    private static final double CARD_TITLE_MAX_HEIGHT = 40;
    /** How long the pointer must rest on a card before its tooltip shows. */
    private static final Duration TOOLTIP_DELAY = Duration.millis(400);
    /** Icon size in menu items and zoom buttons. */
    private static final double SMALL_ICON_SIZE = 18;
    /** The least vertical pull of an edge's curve. */
    private static final double MIN_BEND = 24;
    /** The share of a card's width that the ends of its edges spread over. */
    private static final double SPREAD_SHARE = 0.5;
    /** The most space between the ends of two edges on one card. */
    private static final double MAX_SPREAD_STEP = 22;
    /** The space between the legend's items. */
    private static final double LEGEND_SPACING = 18;
    /** The space between a legend sample and its text. */
    private static final double LEGEND_ITEM_SPACING = 8;
    /** The width of a legend swatch. */
    private static final double SWATCH_WIDTH = 22;
    /** The height of a legend swatch. */
    private static final double SWATCH_HEIGHT = 14;
    /** The y coordinate of the legend arrow's shaft. */
    private static final double SAMPLE_Y = 7;
    /** The length of the legend arrow's shaft. */
    private static final double SAMPLE_SHAFT_LENGTH = 16;
    /** Half the width of the legend arrow's head. */
    private static final double SAMPLE_HEAD_HALF_WIDTH = 4;
    /** The x coordinate of the legend arrow's tip. */
    private static final double SAMPLE_TIP_X = 23;
    /** Width and height of the dotted background's tile, in pixels. */
    private static final int DOT_TILE_SIZE = 22;

    /** The topic graph's view model. */
    private final TopicViewModel topicVm;
    /** The node actions: expand, regenerate, rename, add a child, delete, toggle mastery. */
    private final ConceptActions actions;
    /** The graph's title: the topic's name. */
    private final Label title = new Label();
    /** Shows the topic's errors. */
    private final MessageBanner errorBanner = new MessageBanner();
    /** The visible area; it clips the graph. */
    private final Pane viewport = new Pane();
    /** The edges, drawn under the cards. */
    private final Group edgeLayer = new Group();
    /** The cards. */
    private final Group cardLayer = new Group();
    /** Everything that pans and zooms together. */
    private final Group world = new Group(edgeLayer, cardLayer);
    /** How far the graph is moved. */
    private final Translate pan = new Translate();
    /** How far the graph is zoomed. */
    private final Scale zoom = new Scale(1, 1, 0, 0);
    /** Shows each topic error once. */
    private final FreshError topicError = new FreshError();
    /** Shows each node detail error once. */
    private final FreshError detailError = new FreshError();
    /** Shows each save warning once. */
    private final FreshError saveWarning = new FreshError();
    /** A save warning waiting for its expansion to end before it shows, or null if none is. */
    private String pendingSaveWarning;
    /** Called when the user opens an expanded node. */
    private Consumer<String> onOpenNode = nodeId -> { };
    /** The right-click menu now open, so a second right-click replaces it; null if none. */
    private ContextMenu openMenu;

    /** The cards' world bounds, as minX, minY, maxX, maxY; null while empty. */
    private double[] bounds;
    /** The centre of the selected card, or else the root's; null while empty. */
    private double[] focus;
    /** The id of the topic last drawn, to tell when another opens. */
    private String shownTopicId;
    /** How many nodes were drawn last, to tell when nodes are added. */
    private int shownNodeCount;
    /** Whether the graph should be fitted to the window when it next has a size. */
    private boolean needsFit;
    /** The pointer's x position when a drag last moved. */
    private double dragX;
    /** The pointer's y position when a drag last moved. */
    private double dragY;

    /**
     * Creates the screen and starts listening to its view models.
     *
     * @param topicVm      the graph's view model
     * @param nodeDetailVm the node detail's view model, whose errors the
     *                     right-click actions report
     * @param actions      the actions on a concept
     */
    public GraphView(TopicViewModel topicVm, NodeDetailViewModel nodeDetailVm, ConceptActions actions) {
        this.topicVm = topicVm;
        this.actions = actions;
        getStyleClass().add("graph-screen");

        title.getStyleClass().add("screen-title");
        Label hint = new Label(HINT);
        hint.getStyleClass().add("screen-hint");
        VBox header = new VBox(HEADER_SPACING, title, hint);
        header.getStyleClass().addAll("screen-header", "graph-header");
        StackPane bannerBox = new StackPane(errorBanner);
        bannerBox.getStyleClass().add("graph-banner-area");
        bannerBox.visibleProperty().bind(errorBanner.visibleProperty());
        bannerBox.managedProperty().bind(errorBanner.managedProperty());
        setTop(new VBox(header, bannerBox));

        world.getTransforms().addAll(pan, zoom);
        viewport.getChildren().add(world);
        viewport.getStyleClass().add("graph-viewport");
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(viewport.widthProperty());
        clip.heightProperty().bind(viewport.heightProperty());
        viewport.setClip(clip);
        viewport.setBackground(new Background(new BackgroundFill(dotPattern(), null, null)));
        viewport.setOnMousePressed(this::startDrag);
        viewport.setOnMouseDragged(this::drag);
        viewport.setOnScroll(this::scroll);
        viewport.widthProperty().addListener((observable, before, after) -> fitIfNeeded());
        viewport.heightProperty().addListener((observable, before, after) -> fitIfNeeded());

        Node controls = zoomControls();
        Node legend = legend();
        StackPane canvas = new StackPane(viewport, controls, legend);
        StackPane.setAlignment(controls, Pos.BOTTOM_LEFT);
        StackPane.setAlignment(legend, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(controls, new Insets(0, 0, OVERLAY_MARGIN, OVERLAY_MARGIN));
        StackPane.setMargin(legend, new Insets(0, OVERLAY_MARGIN, OVERLAY_MARGIN, 0));
        setCenter(canvas);

        errorBanner.setOnClose(errorBanner::hide);
        visibleProperty().addListener((observable, was, now) -> {
            if (!now) {
                errorBanner.hide();
            }
        });
        actions.addListener(new ConceptActions.Listener() {
            @Override
            public void actionStarted() {
                topicError.forget();
                detailError.forget();
                saveWarning.forget();
                pendingSaveWarning = null;
                errorBanner.hide();
            }

            @Override
            public void busyChanged() {
                render(GraphView.this.topicVm.getState());
                showPendingSaveWarning();
            }
        });
        topicVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onTopicChanged((TopicViewState) event.getNewValue())));
        nodeDetailVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onNodeDetailChanged((NodeDetailViewState) event.getNewValue())));
    }

    /**
     * Sets what happens when an expanded concept is clicked.
     *
     * @param onOpenNode receives the concept's id
     */
    public void setOnOpenNode(Consumer<String> onOpenNode) {
        this.onOpenNode = onOpenNode;
    }

    /** Zooms and moves the graph so that all of it shows, no larger than full size. */
    public void fit() {
        fit(MIN_SCALE);
    }

    /**
     * Zooms and moves the graph so that all of it shows, no larger than full
     * size and no smaller than a given scale. If it doesn't fit at that
     * scale, the selected concept (or else the root) is centred instead.
     *
     * @param minScale the smallest scale to use
     */
    private void fit(double minScale) {
        double width = viewport.getWidth();
        double height = viewport.getHeight();
        if (bounds == null || width <= 0 || height <= 0) {
            return;
        }
        needsFit = false;
        double graphWidth = bounds[RIGHT] - bounds[LEFT] + 2 * FIT_MARGIN;
        double graphHeight = bounds[BOTTOM] - bounds[TOP] + 2 * FIT_MARGIN;
        double scale = clamp(Math.min(1, Math.min(width / graphWidth, height / graphHeight)));
        if (scale < minScale && focus != null) {
            scale = minScale;
            pan.setX(width / 2 - scale * focus[0]);
            pan.setY(height / 2 - scale * focus[1]);
        } else {
            pan.setX(width / 2 - scale * (bounds[LEFT] + bounds[RIGHT]) / 2);
            pan.setY(Math.max(FIT_MARGIN * scale, (height - scale * (bounds[BOTTOM] - bounds[TOP])) / 2)
                    - scale * bounds[TOP]);
        }
        zoom.setX(scale);
        zoom.setY(scale);
    }

    /**
     * Redraws the graph for a new topic state. Asks for a fit to the window when a
     * different topic arrives or nodes were added, and shows or hides the topic's
     * error banner.
     *
     * @param state the topic's new state
     */
    private void onTopicChanged(TopicViewState state) {
        TopicDto topic = state.topic();
        if (topic != null && (!topic.topicId().equals(shownTopicId) || topic.nodes().size() > shownNodeCount)) {
            needsFit = true;
        }
        shownTopicId = topic == null ? null : topic.topicId();
        shownNodeCount = topic == null ? 0 : topic.nodes().size();
        if (topicError.isNew(state, state.errorMessage()) && isVisible()) {
            showTopicError(state);
        } else if (state.errorMessage() == null && errorBanner.getStyleClass().contains("topic-error")) {
            errorBanner.hide();
        }
        if (saveWarning.isNew(state, state.saveWarning()) && isVisible()) {
            pendingSaveWarning = state.saveWarning();
        }
        render(state);
        showPendingSaveWarning();
    }

    /**
     * Shows the waiting save warning once no expansion is running, so the
     * card no longer says "Expanding…" when it appears. The change it is
     * about did happen, so it is a warning, without Retry.
     */
    private void showPendingSaveWarning() {
        if (pendingSaveWarning == null || actions.expandingNodeId() != null) {
            return;
        }
        TopicBanner banner = TopicBanner.forSaveWarning(pendingSaveWarning);
        pendingSaveWarning = null;
        errorBanner.getStyleClass().remove("topic-error");
        errorBanner.show(banner.kind(), banner.text());
    }

    /**
     * Shows a node detail error on this screen's banner, if the graph is the screen
     * being shown.
     *
     * @param state the node detail's new state
     */
    private void onNodeDetailChanged(NodeDetailViewState state) {
        if (detailError.isNew(state, state.errorMessage()) && isVisible()) {
            errorBanner.getStyleClass().remove("topic-error");
            errorBanner.show(MessageBanner.Kind.ERROR, state.errorMessage());
        }
    }

    /**
     * Shows the graph's error. If an expansion is running, the error is its
     * failure, so the banner names the concept and offers Retry (frame 18).
     *
     * @param state the graph's state, with an error
     */
    private void showTopicError(TopicViewState state) {
        String expanding = actions.expandingNodeId();
        NodeDto node = expanding == null ? null : find(state.topic(), expanding);
        String expandingTitle = node == null ? null : node.title();
        TopicBanner banner = TopicBanner.forError(state.errorMessage(), expandingTitle);
        errorBanner.getStyleClass().remove("topic-error");
        if (banner.offersRetry()) {
            String nodeId = node.nodeId();
            Runnable retry = () -> retryExpansion(nodeId);
            errorBanner.show(banner.kind(), banner.text(), "Retry", retry);
        } else {
            errorBanner.show(banner.kind(), banner.text());
        }
        errorBanner.getStyleClass().add("topic-error");
    }

    /**
     * Hides the error and runs the failed expansion again.
     *
     * @param nodeId the id of the concept to expand
     */
    private void retryExpansion(String nodeId) {
        errorBanner.hide();
        actions.expand(nodeId);
    }

    /**
     * Redraws the whole graph from the state.
     *
     * @param state the state to draw
     */
    private void render(TopicViewState state) {
        edgeLayer.getChildren().clear();
        cardLayer.getChildren().clear();
        focus = null;
        TopicDto topic = state.topic();
        if (topic == null) {
            title.setText("");
            bounds = null;
            return;
        }
        NodeDto root = find(topic, topic.rootNodeId());
        title.setText(root == null ? "" : root.title());

        List<String> ids = topic.nodes().stream().map(NodeDto::nodeId).toList();
        GraphLayout.Result layout = GraphLayout.layout(topic.rootNodeId(), ids, topic.edges(),
                id -> width(topic, id), ROW_HEIGHT, GAP);
        Map<String, GraphLayout.Point> points = layout.points();
        Map<String, double[]> boxes = new HashMap<>();
        double[] extent = null;
        for (NodeDto node : topic.nodes()) {
            GraphLayout.Point point = points.get(node.nodeId());
            double w = width(topic, node.nodeId());
            double h = height(topic, node.nodeId());
            double[] box = {point.x() - w / 2, point.y() - h / 2, point.x() + w / 2, point.y() + h / 2};
            boxes.put(node.nodeId(), box);
            extent = extent == null ? box.clone() : union(extent, box);
            boolean focused = state.selectedNodeId() == null ? node.nodeId().equals(topic.rootNodeId())
                    : node.nodeId().equals(state.selectedNodeId());
            if (focused) {
                focus = new double[] {point.x(), point.y()};
            }
            Region card = card(topic, node, state.selectedNodeId());
            card.relocate(box[LEFT], box[TOP]);
            cardLayer.getChildren().add(card);
        }
        bounds = extent;
        drawEdges(topic.edges(), boxes, layout.bends());
        fitIfNeeded();
    }

    /** Fits the graph to the window if it hasn't been moved or zoomed by the user since it was drawn. */
    private void fitIfNeeded() {
        if (needsFit) {
            fit(AUTO_FIT_MIN_SCALE);
        }
    }

    /**
     * Builds a concept's card: its state icon (or a spinner), title and status.
     *
     * @param topic      the topic
     * @param node       the concept
     * @param selectedId the selected concept's id, or null
     * @return the card
     */
    private Region card(TopicDto topic, NodeDto node, String selectedId) {
        boolean isRoot = node.nodeId().equals(topic.rootNodeId());
        boolean expanding = node.nodeId().equals(actions.expandingNodeId());
        boolean regenerating = actions.isRegenerating(node.nodeId());

        double iconSize = isRoot ? ROOT_ICON_SIZE : CARD_ICON_SIZE;
        Node icon;
        if (expanding || regenerating) {
            ProgressIndicator spinner = new ProgressIndicator();
            spinner.setPrefSize(iconSize, iconSize);
            spinner.setMaxSize(iconSize, iconSize);
            icon = spinner;
        } else {
            icon = Icons.state(node.state(), iconSize);
        }
        double textWidth = width(topic, node.nodeId()) - 2 * CARD_PADDING - iconSize - ICON_GAP;
        Label name = new Label(node.title());
        name.getStyleClass().add("card-title");
        name.setWrapText(true);
        name.setPrefWidth(textWidth);
        name.setMaxWidth(textWidth);
        double titleMaxHeight = isRoot ? ROOT_TITLE_MAX_HEIGHT : CARD_TITLE_MAX_HEIGHT;
        name.setMaxHeight(titleMaxHeight);
        Label status = new Label(expanding ? "Expanding…" : regenerating ? "Regenerating…" : stateName(node));
        status.getStyleClass().add("card-status");
        VBox text = new VBox(1, name, status);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox card = new HBox(ICON_GAP, icon, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("concept-card", "state-" + node.state().toLowerCase());
        if (isRoot) {
            card.getStyleClass().add("root");
        }
        if (!node.expanded()) {
            card.getStyleClass().add("unexpanded");
        }
        if (node.nodeId().equals(selectedId)) {
            card.getStyleClass().add("selected");
        }
        if (expanding) {
            card.getStyleClass().add("expanding");
        }
        double w = width(topic, node.nodeId());
        double h = height(topic, node.nodeId());
        card.setMinSize(w, h);
        card.setPrefSize(w, h);
        card.setMaxSize(w, h);
        growOnHover(card, name, status, textWidth, h, titleMaxHeight);

        Tooltip tip = new Tooltip(node.expanded() ? "Click to open" : "Click to expand");
        tip.setShowDelay(TOOLTIP_DELAY);
        Tooltip.install(card, tip);
        card.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.isStillSincePress()) {
                event.consume();
                if (node.expanded()) {
                    onOpenNode.accept(node.nodeId());
                } else {
                    actions.expand(node.nodeId());
                }
            }
        });
        card.setOnContextMenuRequested(event -> {
            if (openMenu != null) {
                openMenu.hide();
            }
            openMenu = contextMenu(node, isRoot);
            openMenu.show(card, event.getScreenX(), event.getScreenY());
            event.consume();
        });
        return card;
    }

    /**
     * Lets a card whose title is cut short grow while the mouse is over it, so
     * the whole title shows. The card grows about its centre and is brought to
     * the front, over its neighbours; the layout does not change. It shrinks
     * back when the mouse leaves.
     *
     * @param card           the card
     * @param name           its title label
     * @param status         its status label
     * @param textWidth      the width the title wraps at
     * @param height         the card's usual height
     * @param titleMaxHeight the title's usual maximum height
     */
    private static void growOnHover(Region card, Label name, Label status, double textWidth, double height,
            double titleMaxHeight) {
        Timeline[] running = new Timeline[1];
        card.setOnMouseEntered(event -> {
            name.setMaxHeight(Region.USE_PREF_SIZE);
            double full = card.snappedTopInset() + card.snappedBottomInset() + name.prefHeight(textWidth) + 1
                    + status.prefHeight(-1);
            if (full <= height) {
                name.setMaxHeight(titleMaxHeight);
                return;
            }
            card.toFront();
            resizeCard(card, running, full, null);
        });
        card.setOnMouseExited(event -> resizeCard(card, running, height, () -> name.setMaxHeight(titleMaxHeight)));
    }

    /**
     * Animates a card to a new height, keeping its centre where it is.
     *
     * @param card    the card
     * @param running the animation now running on this card, replaced by the new one
     * @param height  the height to reach
     * @param after   what to do once it is reached, or null
     */
    private static void resizeCard(Region card, Timeline[] running, double height, Runnable after) {
        if (running[0] != null) {
            running[0].stop();
        }
        double centreY = card.getLayoutY() + card.getPrefHeight() / 2;
        Timeline grow = new Timeline(new KeyFrame(GROW_TIME,
                new KeyValue(card.minHeightProperty(), height, Interpolator.EASE_BOTH),
                new KeyValue(card.prefHeightProperty(), height, Interpolator.EASE_BOTH),
                new KeyValue(card.maxHeightProperty(), height, Interpolator.EASE_BOTH),
                new KeyValue(card.layoutYProperty(), centreY - height / 2, Interpolator.EASE_BOTH)));
        if (after != null) {
            grow.setOnFinished(event -> after.run());
        }
        running[0] = grow;
        grow.play();
    }

    /**
     * Builds a concept's right-click menu (frame 08).
     *
     * @param node   the concept
     * @param isRoot whether it is the root, which can't be deleted
     * @return the menu
     */
    private ContextMenu contextMenu(NodeDto node, boolean isRoot) {
        boolean mastered = "MASTERED".equals(node.state());
        MenuItem toggle = item(mastered ? "Unmark as Mastered" : "Mark as Mastered", Icons.Shape.CHECK,
                () -> actions.toggleMastery(node.nodeId()));
        MenuItem regenerate = item("Regenerate Overview", Icons.Shape.REFRESH,
                () -> actions.regenerate(node.nodeId()));
        regenerate.setDisable(!node.expanded() || actions.isRegenerating(node.nodeId()));
        MenuItem rename = item("Rename", Icons.Shape.PENCIL, () -> actions.rename(node));
        MenuItem addChild = item("Add Child Concept", Icons.Shape.CHILD, () -> actions.addChild(node));
        MenuItem ask = item("Ask a Question", Icons.Shape.CHAT, () -> actions.openConversation(node.nodeId()));
        MenuItem delete = item("Delete", Icons.Shape.TRASH, () -> actions.delete(node.nodeId()));
        delete.getStyleClass().add("danger");
        delete.setDisable(isRoot);
        ContextMenu menu = new ContextMenu(toggle, regenerate, rename, addChild, ask, new SeparatorMenuItem(),
                delete);
        menu.getStyleClass().add("concept-menu");
        return menu;
    }

    /**
     * Builds a menu item with an icon.
     *
     * @param text   the item's label
     * @param shape  its icon
     * @param action what it does
     * @return the item
     */
    static MenuItem item(String text, Icons.Shape shape, Runnable action) {
        MenuItem item = new MenuItem(text, Icons.icon(shape, SMALL_ICON_SIZE));
        item.setOnAction(event -> action.run());
        return item;
    }

    /**
     * Draws the edges as curves from the bottom of a card to the top of the
     * next, with an arrowhead. An edge that skips rows passes straight down
     * through each row it crosses, between that row's cards. The edges leaving
     * (or reaching) a card are spread along its edge, in the order of where
     * they go (or come from).
     *
     * @param edges the edges
     * @param boxes each card's bounds, by id
     * @param bends the bend points of the edges that skip rows
     */
    private void drawEdges(List<EdgeDto> edges, Map<String, double[]> boxes,
            Map<EdgeDto, List<GraphLayout.Point>> bends) {
        List<EdgeDto> shown = edges.stream()
                .filter(edge -> boxes.containsKey(edge.fromNodeId()) && boxes.containsKey(edge.toNodeId()))
                .toList();
        Map<EdgeDto, Double> startX = spread(shown, boxes, bends, true);
        Map<EdgeDto, Double> endX = spread(shown, boxes, bends, false);
        for (EdgeDto edge : shown) {
            double ex = endX.get(edge);
            double ey = boxes.get(edge.toNodeId())[TOP];
            double tipY = ey - ARROW_LENGTH;
            Path path = new Path(new MoveTo(startX.get(edge), boxes.get(edge.fromNodeId())[BOTTOM]));
            for (GraphLayout.Point bend : bends.getOrDefault(edge, List.of())) {
                curveTo(path, bend.x(), bend.y() - CARD_HEIGHT / 2);
                path.getElements().add(new LineTo(bend.x(), bend.y() + CARD_HEIGHT / 2));
            }
            curveTo(path, ex, tipY);
            path.getStyleClass().add("graph-edge");
            Polygon arrow = new Polygon(ex - ARROW_HALF_WIDTH, tipY, ex + ARROW_HALF_WIDTH, tipY, ex, ey);
            arrow.getStyleClass().add("graph-arrow");
            edgeLayer.getChildren().addAll(path, arrow);
        }
    }

    /**
     * Adds a curve that leaves the path's end going down and arrives going down.
     *
     * @param path the path
     * @param x    the end's x
     * @param y    the end's y
     */
    private static void curveTo(Path path, double x, double y) {
        double fromX;
        double fromY;
        Object last = path.getElements().get(path.getElements().size() - 1);
        if (last instanceof MoveTo move) {
            fromX = move.getX();
            fromY = move.getY();
        } else {
            LineTo line = (LineTo) last;
            fromX = line.getX();
            fromY = line.getY();
        }
        double bend = Math.max(MIN_BEND, Math.abs(y - fromY) / 2);
        path.getElements().add(new CubicCurveTo(fromX, fromY + bend, x, y - bend, x, y));
    }

    /**
     * Spreads the ends of the edges along each card's bottom (outgoing) or
     * top (incoming) edge.
     *
     * @param edges    the edges
     * @param boxes    each card's bounds, by id
     * @param bends    each edge's bend points
     * @param outgoing true for the start points, false for the end points
     * @return each edge's x coordinate at that end
     */
    private static Map<EdgeDto, Double> spread(List<EdgeDto> edges, Map<String, double[]> boxes,
            Map<EdgeDto, List<GraphLayout.Point>> bends, boolean outgoing) {
        Map<String, List<EdgeDto>> byCard = new HashMap<>();
        for (EdgeDto edge : edges) {
            String card = outgoing ? edge.fromNodeId() : edge.toNodeId();
            byCard.computeIfAbsent(card, key -> new ArrayList<>()).add(edge);
        }
        Map<EdgeDto, Double> xs = new HashMap<>();
        byCard.forEach((card, list) -> {
            list.sort(Comparator.comparingDouble(edge -> otherEndX(edge, boxes, bends, outgoing)));
            double[] box = boxes.get(card);
            double usable = (box[RIGHT] - box[LEFT]) * SPREAD_SHARE;
            double step = list.size() > 1 ? Math.min(MAX_SPREAD_STEP, usable / (list.size() - 1)) : 0;
            for (int i = 0; i < list.size(); i++) {
                xs.put(list.get(i), centreX(box) + (i - (list.size() - 1) / 2.0) * step);
            }
        });
        return xs;
    }

    /**
     * Returns the smallest bounds that hold both bounds.
     *
     * @param a one set of bounds, {left, top, right, bottom}
     * @param b the other
     * @return the bounds around both
     */
    private static double[] union(double[] a, double[] b) {
        double left = Math.min(a[LEFT], b[LEFT]);
        double top = Math.min(a[TOP], b[TOP]);
        double right = Math.max(a[RIGHT], b[RIGHT]);
        double bottom = Math.max(a[BOTTOM], b[BOTTOM]);
        return new double[] {left, top, right, bottom};
    }

    /**
     * Returns where an edge goes from a card (or comes from): its first (or
     * last) bend, or else the card at its other end.
     *
     * @param edge     the edge
     * @param boxes    each card's bounds, by id
     * @param bends    each edge's bend points
     * @param outgoing true to look from the edge's start, false from its end
     * @return the x coordinate the edge heads towards
     */
    private static double otherEndX(EdgeDto edge, Map<String, double[]> boxes,
            Map<EdgeDto, List<GraphLayout.Point>> bends, boolean outgoing) {
        List<GraphLayout.Point> points = bends.getOrDefault(edge, List.of());
        if (!points.isEmpty()) {
            return points.get(outgoing ? 0 : points.size() - 1).x();
        }
        return centreX(boxes.get(outgoing ? edge.toNodeId() : edge.fromNodeId()));
    }

    private static double centreX(double[] box) {
        return (box[LEFT] + box[RIGHT]) / 2;
    }

    /**
     * Builds the zoom in, zoom out and fit buttons.
     *
     * @return the controls
     */
    private Node zoomControls() {
        Button in = zoomButton(Icons.Shape.PLUS, "Zoom in", () -> zoomBy(ZOOM_STEP));
        Button out = zoomButton(Icons.Shape.MINUS, "Zoom out", () -> zoomBy(1 / ZOOM_STEP));
        Button fitButton = zoomButton(Icons.Shape.FIT, "Fit to window", this::fit);
        VBox controls = new VBox(in, out, fitButton);
        controls.getStyleClass().add("zoom-controls");
        controls.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return controls;
    }

    private static Button zoomButton(Icons.Shape shape, String tip, Runnable action) {
        Button button = new Button();
        button.getStyleClass().add("zoom-button");
        button.setGraphic(Icons.icon(shape, SMALL_ICON_SIZE));
        button.setTooltip(new Tooltip(tip));
        button.setOnAction(event -> action.run());
        return button;
    }

    /**
     * Builds the legend of card styles and arrows.
     *
     * @return the legend
     */
    private Node legend() {
        HBox legend = new HBox(LEGEND_SPACING,
                legendItem(swatch("unvisited"), "Unvisited"),
                legendItem(swatch("unexpanded"), "Not expanded yet"),
                legendItem(swatch("visited"), "Visited"),
                legendItem(swatch("mastered"), "Mastered"),
                legendItem(arrowSample(), "A → B: B builds on A"));
        legend.getStyleClass().add("graph-legend");
        legend.setAlignment(Pos.CENTER_LEFT);
        legend.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return legend;
    }

    private static Node legendItem(Node sample, String text) {
        Label label = new Label(text);
        label.getStyleClass().add("legend-text");
        HBox item = new HBox(LEGEND_ITEM_SPACING, sample, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private static Node swatch(String kind) {
        Region swatch = new Region();
        swatch.getStyleClass().addAll("legend-swatch", "swatch-" + kind);
        swatch.setMinSize(SWATCH_WIDTH, SWATCH_HEIGHT);
        swatch.setPrefSize(SWATCH_WIDTH, SWATCH_HEIGHT);
        swatch.setMaxSize(SWATCH_WIDTH, SWATCH_HEIGHT);
        return swatch;
    }

    /**
     * Draws a small arrow for the legend, in the same style as the graph's edges.
     *
     * @return the arrow
     */
    private static Node arrowSample() {
        Line line = new Line(0, SAMPLE_Y, SAMPLE_SHAFT_LENGTH, SAMPLE_Y);
        line.getStyleClass().add("graph-edge");
        double headTop = SAMPLE_Y - SAMPLE_HEAD_HALF_WIDTH;
        double headBottom = SAMPLE_Y + SAMPLE_HEAD_HALF_WIDTH;
        Polygon head = new Polygon(SAMPLE_SHAFT_LENGTH, headTop, SAMPLE_SHAFT_LENGTH, headBottom,
                SAMPLE_TIP_X, SAMPLE_Y);
        head.getStyleClass().add("graph-arrow");
        return new Group(line, head);
    }

    /**
     * Zooms around the centre of the viewport.
     *
     * @param factor the amount to multiply the scale by
     */
    private void zoomBy(double factor) {
        zoomAround(factor, viewport.getWidth() / 2, viewport.getHeight() / 2);
    }

    /**
     * Zooms keeping one point of the viewport still.
     *
     * @param factor how much to zoom in (above 1) or out (below 1)
     * @param x      the still point's x, in the viewport
     * @param y      the still point's y, in the viewport
     */
    private void zoomAround(double factor, double x, double y) {
        double old = zoom.getX();
        double scale = clamp(old * factor);
        double ratio = scale / old;
        pan.setX(x - (x - pan.getX()) * ratio);
        pan.setY(y - (y - pan.getY()) * ratio);
        zoom.setX(scale);
        zoom.setY(scale);
        needsFit = false;
    }

    /**
     * Remembers where a drag started.
     *
     * @param event the mouse press
     */
    private void startDrag(MouseEvent event) {
        dragX = event.getX();
        dragY = event.getY();
    }

    /**
     * Pans the graph by how far the mouse moved since the last drag event, and
     * stops it from fitting itself to the window again.
     *
     * @param event the mouse drag
     */
    private void drag(MouseEvent event) {
        if (!event.isPrimaryButtonDown()) {
            return;
        }
        pan.setX(pan.getX() + event.getX() - dragX);
        pan.setY(pan.getY() + event.getY() - dragY);
        dragX = event.getX();
        dragY = event.getY();
        needsFit = false;
    }

    /**
     * Zooms around the pointer on Ctrl or Cmd with the wheel, and pans otherwise.
     *
     * @param event the scroll
     */
    private void scroll(ScrollEvent event) {
        if (event.isControlDown() || event.isShortcutDown()) {
            zoomAround(event.getDeltaY() > 0 ? ZOOM_STEP : 1 / ZOOM_STEP, event.getX(), event.getY());
        } else {
            pan.setX(pan.getX() + event.getDeltaX());
            pan.setY(pan.getY() + event.getDeltaY());
            needsFit = false;
        }
        event.consume();
    }

    /**
     * Keeps a zoom scale between the allowed minimum and maximum.
     *
     * @param scale the wanted scale
     * @return the scale within the limits
     */
    private static double clamp(double scale) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
    }

    /**
     * Returns the width of a concept's card: the root's is wider than the others.
     *
     * @param topic  the topic shown
     * @param nodeId the concept's id
     * @return the card width
     */
    private static double width(TopicDto topic, String nodeId) {
        return nodeId.equals(topic.rootNodeId()) ? ROOT_WIDTH : CARD_WIDTH;
    }

    /**
     * Returns the height of a concept's card: the root's is taller than the others.
     *
     * @param topic  the topic shown
     * @param nodeId the concept's id
     * @return the card height
     */
    private static double height(TopicDto topic, String nodeId) {
        return nodeId.equals(topic.rootNodeId()) ? ROOT_HEIGHT : CARD_HEIGHT;
    }

    /**
     * Returns how a state reads on a card or badge.
     *
     * @param node the concept
     * @return "Unvisited", "Visited" or "Mastered"
     */
    static String stateName(NodeDto node) {
        String state = node.state();
        return state.charAt(0) + state.substring(1).toLowerCase();
    }

    /**
     * Finds a concept in a topic.
     *
     * @param topic  the topic, possibly null
     * @param nodeId the concept's id
     * @return the concept, or null if the topic or concept isn't found
     */
    private static NodeDto find(TopicDto topic, String nodeId) {
        if (topic == null) {
            return null;
        }
        return topic.nodes().stream().filter(node -> node.nodeId().equals(nodeId)).findFirst().orElse(null);
    }

    /**
     * Draws the dotted background's tile: one grey dot on the canvas colour.
     *
     * @return the repeating pattern
     */
    private static ImagePattern dotPattern() {
        int size = DOT_TILE_SIZE;
        WritableImage tile = new WritableImage(size, size);
        PixelWriter pixels = tile.getPixelWriter();
        Color canvas = Color.web("#f8fafc");
        Color dot = Color.web("#d5dce6");
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                pixels.setColor(x, y, x < 2 && y < 2 ? dot : canvas);
            }
        }
        return new ImagePattern(tile, 0, 0, size, size, false);
    }
}
