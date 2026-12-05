package view;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Map;

import interface_adapter.load_topic.LoadTopicController;
import interface_adapter.notice.NoticeController;
import interface_adapter.open_conversation.OpenConversationController;
import interface_adapter.open_node.OpenNodeController;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import interface_adapter.view_model.startup.StartupViewModel;
import interface_adapter.view_model.startup.StartupViewState;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import use_case.gateway.TopicSummary;
import use_case.share.TopicDto;
import view.components.ConfirmDialog;
import view.components.Icons;
import view.components.MessageBanner;

/**
 * The main window: a sidebar ("New Topic", the saved topics, Settings) and a
 * content area showing one screen at a time, with banners above it and a
 * layer for dialogs over everything.
 *
 * <p>The main window alone decides which screen is shown. It keeps the
 * current screen itself and changes it on these events; views and presenters
 * never switch screens:
 * <table>
 * <caption>Navigation</caption>
 * <tr><th>Event</th><th>Screen</th></tr>
 * <tr><td>App start</td><td>Launcher</td></tr>
 * <tr><td>{@code TopicViewModel} receives a topic after a create or load request
 * (a topic with a new root, or one asked for from the sidebar)</td><td>Graph</td></tr>
 * <tr><td>{@link #openNode(String)}: an expanded concept is clicked on the graph, or its
 * chip on node detail (UI-only; then UC-3 runs)</td><td>Node detail</td></tr>
 * <tr><td>{@link #openConversation(String)}: "Ask a Question" on a concept (UI-only;
 * then UC-9 runs)</td><td>Conversation</td></tr>
 * <tr><td>{@link #askQuestion(String, String)}: a question typed on node detail
 * (UI-only; then UC-9 and UC-10 run)</td><td>Conversation</td></tr>
 * <tr><td>← back on node detail or on the conversation ({@link #showGraph()},
 * UI-only)</td><td>Graph</td></tr>
 * <tr><td>Node-detail state reset to empty while on node detail (e.g. the open
 * node was deleted)</td><td>Graph</td></tr>
 * <tr><td>Conversation state reset to empty while on the conversation (e.g. its
 * node was deleted)</td><td>Graph</td></tr>
 * <tr><td>"New Topic" in the sidebar (UI-only)</td><td>Launcher</td></tr>
 * <tr><td>Settings button, or "Open Settings" on a notice</td><td>Settings dialog over
 * the current screen</td></tr>
 * <tr><td>Fatal {@code StartupViewState.errorMessage}</td><td>Dialog with OK only,
 * then exit</td></tr>
 * </table>
 * A state reset that carries an error (a failed open) keeps the screen, so the
 * error stays visible. Expanding a concept fills the node-detail state too, but
 * the screen stays on the graph (GUI decision E15).
 *
 * <p>Banners: the shared notice (with "Open Settings" when it offers it), any
 * non-fatal launcher error (a topic that couldn't be created or opened), and
 * "Settings saved." are shown above whichever screen is visible.
 */
public class MainWindow extends StackPane implements DialogHost {

    /** The screens of the content area. */
    enum Screen {
        /** The launcher, for a new topic. */
        LAUNCHER,
        /** The concept graph. */
        GRAPH,
        /** One concept's detail page. */
        NODE_DETAIL,
        /** One concept's conversation. */
        CONVERSATION
    }

    static final String NO_TOPICS = "No topics yet.\nType a concept on the right to create your first one.";
    static final String SETTINGS_SAVED = "Settings saved.";
    private static final DateTimeFormatter UPDATED_AT = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault());

    private final LoadTopicController loadTopicController;
    private final OpenNodeController openNodeController;
    private final OpenConversationController openConversationController;
    private final StartupView startupView;
    private final NodeDetailView nodeDetailView;
    private final ConversationView conversationView;
    private final SettingsDialog settingsDialog;
    private final Runnable onExit;
    private final Map<Screen, Node> screens;

    private final VBox topicList = new VBox(4);
    private final MessageBanner noticeBanner = new MessageBanner();
    private final MessageBanner errorBanner = new MessageBanner();
    private final MessageBanner successBanner = new MessageBanner();
    private final VBox bannerArea = new VBox(10, noticeBanner, errorBanner, successBanner);
    private final StackPane dialogLayer = new StackPane();

    private Screen current;
    private List<TopicSummary> topics = List.of();
    /** The id of the topic shown, highlighted in the sidebar; null if none is. */
    private String openTopicId;
    /** The id of the topic asked for from the sidebar, until its result arrives. */
    private String requestedTopicId;
    private String shownRootNodeId;
    private boolean fatalShown;

    /**
     * Creates the main window and starts listening to the view models.
     *
     * @param startupVm                  the launcher's view model (topics, errors)
     * @param topicVm                    the graph's view model
     * @param nodeDetailVm               the node detail view model
     * @param conversationVm             the conversation's view model
     * @param noticeVm                   the shared notice
     * @param loadTopicController        starts UC-13 when a saved topic is clicked
     * @param openNodeController         starts UC-3 when the graph opens a concept
     * @param openConversationController starts UC-9 when a conversation is opened
     * @param noticeController           clears the notice
     * @param startupView                the launcher screen
     * @param graphView                  the graph screen
     * @param nodeDetailView             the node detail screen
     * @param conversationView           the conversation screen
     * @param settingsDialog             the settings dialog
     * @param onExit                     shuts the app down, after a fatal error
     */
    public MainWindow(StartupViewModel startupVm, TopicViewModel topicVm, NodeDetailViewModel nodeDetailVm,
            ConversationViewModel conversationVm, NoticeViewModel noticeVm,
            LoadTopicController loadTopicController, OpenNodeController openNodeController,
            OpenConversationController openConversationController, NoticeController noticeController,
            StartupView startupView, GraphView graphView, NodeDetailView nodeDetailView,
            ConversationView conversationView,
            SettingsDialog settingsDialog, Runnable onExit) {
        this.loadTopicController = loadTopicController;
        this.openNodeController = openNodeController;
        this.openConversationController = openConversationController;
        this.startupView = startupView;
        this.nodeDetailView = nodeDetailView;
        this.conversationView = conversationView;
        this.settingsDialog = settingsDialog;
        this.onExit = onExit;
        this.screens = Map.of(Screen.LAUNCHER, startupView, Screen.GRAPH, graphView,
                Screen.NODE_DETAIL, nodeDetailView, Screen.CONVERSATION, conversationView);
        getStyleClass().add("main-window");

        StackPane content = new StackPane(startupView, graphView, nodeDetailView, conversationView);
        content.getStyleClass().add("content");
        VBox.setVgrow(content, Priority.ALWAYS);
        bannerArea.getStyleClass().add("banner-area");
        VBox center = new VBox(bannerArea, content);

        BorderPane layout = new BorderPane();
        layout.setLeft(sidebar());
        layout.setCenter(center);

        Region backdrop = new Region();
        backdrop.getStyleClass().add("dialog-backdrop");
        dialogLayer.getChildren().add(backdrop);
        dialogLayer.setVisible(false);
        getChildren().addAll(layout, dialogLayer);
        addEventFilter(KeyEvent.ANY, this::blockKeysBehindDialog);

        noticeBanner.setOnClose(noticeController::dismiss);
        errorBanner.setOnClose(() -> hideBanner(errorBanner));
        successBanner.setOnClose(() -> hideBanner(successBanner));
        settingsDialog.setOnClose(this::closeDialog);
        settingsDialog.setOnSaved(() -> {
            showBanner(successBanner, MessageBanner.Kind.SUCCESS, SETTINGS_SAVED, null, null);
            noticeController.dismiss();
        });
        showTopics();
        showBanners();
        show(Screen.LAUNCHER);

        startupVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onStartupChanged((StartupViewState) event.getNewValue())));
        topicVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onTopicChanged((TopicViewState) event.getNewValue())));
        nodeDetailVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onNodeDetailChanged((NodeDetailViewState) event.getNewValue())));
        conversationVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onConversationChanged((ConversationViewState) event.getNewValue())));
        noticeVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onNoticeChanged((NoticeViewState) event.getNewValue())));
    }

    /**
     * Opens a concept's detail page; the graph calls this when an expanded
     * concept is clicked, and node detail when a concept's chip is.
     *
     * @param nodeId the concept's id
     */
    public void openNode(String nodeId) {
        nodeDetailView.setNode(nodeId);
        show(Screen.NODE_DETAIL);
        openNodeController.execute(nodeId);
    }

    /**
     * Opens a concept's conversation, for "Ask a Question".
     *
     * @param nodeId the concept's id
     */
    @Override
    public void openConversation(String nodeId) {
        conversationView.setNode(nodeId);
        show(Screen.CONVERSATION);
        openConversationController.execute(nodeId);
        conversationView.focusInput();
    }

    /**
     * Opens a concept's conversation and asks a question there; node detail
     * calls this with the question typed in its input.
     *
     * @param nodeId   the concept's id
     * @param question the question
     */
    @Override
    public void askQuestion(String nodeId, String question) {
        openConversation(nodeId);
        conversationView.ask(question);
    }

    /** Shows the graph; the back buttons of node detail and the conversation call this. */
    public void showGraph() {
        show(Screen.GRAPH);
    }

    /**
     * Shows a dialog over everything, on a dimmed backdrop, and gives it the
     * keyboard: until it closes, nothing behind it can be clicked or typed
     * into. Only one dialog is shown at a time: a new one replaces the old.
     *
     * @param dialog the dialog, such as a {@code ConfirmDialog}
     */
    @Override
    public void showDialog(Region dialog) {
        Node backdrop = dialogLayer.getChildren().get(0);
        dialogLayer.getChildren().setAll(backdrop, dialog);
        StackPane.setAlignment(dialog, Pos.CENTER);
        dialogLayer.setVisible(true);
        dialog.requestFocus();
    }

    /** Removes the dialog shown, if any. */
    @Override
    public void closeDialog() {
        Node backdrop = dialogLayer.getChildren().get(0);
        dialogLayer.getChildren().setAll(backdrop);
        dialogLayer.setVisible(false);
    }

    /**
     * Drops a key event aimed at anything behind the dialog shown, such as
     * Enter in the launcher's input under a fatal error.
     *
     * @param event the key event, before any node handles it
     */
    private void blockKeysBehindDialog(KeyEvent event) {
        if (!dialogLayer.isVisible()) {
            return;
        }
        Node target = event.getTarget() instanceof Node node ? node : null;
        while (target != null && target != dialogLayer) {
            target = target.getParent();
        }
        if (target == null) {
            event.consume();
        }
    }

    /** Opens the settings dialog over the current screen. */
    public void openSettings() {
        showDialog(settingsDialog);
        settingsDialog.open();
        settingsDialog.focusInput();
    }

    /**
     * Builds the sidebar: the New Topic button, the list of saved topics and the
     * Settings button.
     *
     * @return the sidebar
     */
    private VBox sidebar() {
        Button newTopic = new Button("New Topic");
        newTopic.getStyleClass().addAll("button-primary", "button-new-topic");
        newTopic.setGraphic(Icons.icon(Icons.Shape.PLUS, 20));
        newTopic.setMaxWidth(Double.MAX_VALUE);
        newTopic.setOnAction(event -> newTopic());

        Label heading = new Label("TOPICS");
        heading.getStyleClass().add("sidebar-heading");
        ScrollPane topicScroll = new ScrollPane(topicList);
        topicScroll.getStyleClass().add("topic-list-scroll");
        topicScroll.setFitToWidth(true);
        topicScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(topicScroll, Priority.ALWAYS);

        Button settings = new Button("Settings");
        settings.getStyleClass().add("sidebar-settings");
        settings.setGraphic(Icons.icon(Icons.Shape.GEAR, 22));
        settings.setMaxWidth(Double.MAX_VALUE);
        settings.setOnAction(event -> openSettings());
        VBox footer = new VBox(settings);
        footer.getStyleClass().add("sidebar-footer");

        VBox sidebar = new VBox(newTopic, heading, topicScroll, footer);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(280);
        sidebar.setMinWidth(220);
        return sidebar;
    }

    /** "New Topic": back to the launcher; no topic is highlighted any more. */
    private void newTopic() {
        openTopicId = null;
        showTopics();
        show(Screen.LAUNCHER);
        startupView.focusInput();
    }

    /**
     * Asks for a saved topic; its result switches to the graph or shows an error.
     *
     * @param topicId the topic's id
     */
    private void loadTopic(String topicId) {
        requestedTopicId = topicId;
        loadTopicController.execute(topicId);
    }

    /**
     * Shows the startup result: refreshes the topic list, shows or hides the
     * non-fatal error banner, and shows the fatal error dialog once.
     *
     * @param state the startup's new state
     */
    private void onStartupChanged(StartupViewState state) {
        topics = state.topics();
        showTopics();
        if (state.nonFatalErrorMessage() != null) {
            requestedTopicId = null;
            showBanner(errorBanner, MessageBanner.Kind.ERROR, state.nonFatalErrorMessage(), null, null);
        } else {
            hideBanner(errorBanner);
        }
        if (state.errorMessage() != null && !fatalShown) {
            fatalShown = true;
            showFatal(state.errorMessage());
        }
    }

    /**
     * Switches to the graph when a created or loaded topic arrives. A created
     * topic has a new root; a loaded one was asked for from the sidebar (it
     * may be the topic already shown).
     *
     * @param state the graph's new state
     */
    private void onTopicChanged(TopicViewState state) {
        TopicDto topic = state.topic();
        if (topic == null) {
            shownRootNodeId = null;
            return;
        }
        boolean newRoot = !topic.rootNodeId().equals(shownRootNodeId);
        boolean requested = requestedTopicId != null;
        shownRootNodeId = topic.rootNodeId();
        requestedTopicId = null;
        if (!topic.topicId().equals(openTopicId)) {
            openTopicId = topic.topicId();
            showTopics();
        }
        if (requested || newRoot) {
            show(Screen.GRAPH);
        }
    }

    /**
     * Returns to the graph when the node detail screen is showing but its node
     * was closed or deleted, and no error is waiting to be shown.
     *
     * @param state the node detail's new state
     */
    private void onNodeDetailChanged(NodeDetailViewState state) {
        if (current == Screen.NODE_DETAIL && state.openedNode() == null && state.errorMessage() == null) {
            show(Screen.GRAPH);
        }
    }

    /**
     * Returns to the graph when the conversation screen is showing but its
     * conversation was closed, and no error is waiting to be shown.
     *
     * @param state the conversation's new state
     */
    private void onConversationChanged(ConversationViewState state) {
        if (current == Screen.CONVERSATION && state.conversation() == null && state.errorMessage() == null) {
            show(Screen.GRAPH);
        }
    }

    /**
     * Shows the notice as an error banner, with an "Open Settings" action when
     * it offers one, or hides the banner when there is no message.
     *
     * @param notice the notice's new state
     */
    private void onNoticeChanged(NoticeViewState notice) {
        if (notice.message() == null) {
            hideBanner(noticeBanner);
            return;
        }
        String action = notice.offerSettings() ? "Open Settings" : null;
        Runnable onAction = notice.offerSettings() ? this::openSettings : null;
        showBanner(noticeBanner, MessageBanner.Kind.ERROR, notice.message(), action, onAction);
    }

    /**
     * Shows the fatal error with OK only; OK shuts the app down.
     *
     * @param message the error
     */
    private void showFatal(String message) {
        ConfirmDialog dialog = new ConfirmDialog(message, "Irminsul can't continue, so this window will close.",
                List.of(), "OK", null, false);
        dialog.setOnConfirm(onExit);
        showDialog(dialog);
    }

    /** Rebuilds the sidebar's topic list, highlighting the topic shown. */
    private void showTopics() {
        topicList.getChildren().clear();
        if (topics.isEmpty()) {
            Label empty = new Label(NO_TOPICS);
            empty.getStyleClass().add("sidebar-empty");
            empty.setWrapText(true);
            topicList.getChildren().add(empty);
            return;
        }
        for (TopicSummary topic : topics) {
            Button item = new Button(topic.name());
            item.getStyleClass().add("topic-item");
            if (topic.id().equals(openTopicId) && current != Screen.LAUNCHER) {
                item.getStyleClass().add("selected");
            }
            item.setGraphic(Icons.icon(Icons.Shape.FILE, 20));
            item.setMaxWidth(Double.MAX_VALUE);
            if (topic.updatedAt() != null) {
                item.setTooltip(new Tooltip("Updated " + UPDATED_AT.format(topic.updatedAt())));
            }
            item.setOnAction(event -> loadTopic(topic.id()));
            topicList.getChildren().add(item);
        }
    }

    /**
     * Shows one screen and hides the others, and refreshes the sidebar to match.
     *
     * @param screen the screen to show
     */
    private void show(Screen screen) {
        current = screen;
        screens.forEach((name, node) -> node.setVisible(name == screen));
        showTopics();
    }

    private void showBanner(MessageBanner banner, MessageBanner.Kind kind, String text, String actionLabel,
            Runnable onAction) {
        banner.show(kind, text, actionLabel, onAction);
        showBanners();
    }

    /**
     * Hides a banner and lays out the remaining ones.
     *
     * @param banner the banner to hide
     */
    private void hideBanner(MessageBanner banner) {
        banner.hide();
        showBanners();
    }

    /** Gives the banner area space only while a banner is shown. */
    private void showBanners() {
        boolean any = noticeBanner.isShowing() || errorBanner.isShowing() || successBanner.isShowing();
        bannerArea.setVisible(any);
        bannerArea.setManaged(any);
    }
}
