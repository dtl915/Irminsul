package app;

import java.nio.file.Path;

import data_access.FileStorageSession;
import data_access.JdbcConversationRepository;
import data_access.JdbcTopicRepository;
import data_access.LocalSettingsGateway;
import data_access.OpenAiLlmGateway;
import data_access.SqliteDatabase;
import interface_adapter.add_child_node.AddChildNodeController;
import interface_adapter.add_child_node.AddChildNodePresenter;
import interface_adapter.ask_question.AskQuestionController;
import interface_adapter.ask_question.AskQuestionPresenter;
import interface_adapter.create_topic.CreateTopicController;
import interface_adapter.create_topic.CreateTopicPresenter;
import interface_adapter.delete_node.DeleteNodeController;
import interface_adapter.delete_node.DeleteNodePresenter;
import interface_adapter.expand_node.ExpandNodeController;
import interface_adapter.expand_node.ExpandNodePresenter;
import interface_adapter.load_topic.LoadTopicController;
import interface_adapter.load_topic.LoadTopicPresenter;
import interface_adapter.notice.NoticeController;
import interface_adapter.open_conversation.OpenConversationController;
import interface_adapter.open_conversation.OpenConversationPresenter;
import interface_adapter.open_node.OpenNodeController;
import interface_adapter.open_node.OpenNodePresenter;
import interface_adapter.regenerate_overview.RegenerateOverviewController;
import interface_adapter.regenerate_overview.RegenerateOverviewPresenter;
import interface_adapter.rename_node.RenameNodeController;
import interface_adapter.rename_node.RenameNodePresenter;
import interface_adapter.settings.SettingsController;
import interface_adapter.settings.SettingsPresenter;
import interface_adapter.startup.StartupController;
import interface_adapter.startup.StartupPresenter;
import interface_adapter.toggle_mastery.ToggleMasteryController;
import interface_adapter.toggle_mastery.ToggleMasteryPresenter;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.settings.SettingsViewModel;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.add_child_node.AddChildNodeInputBoundary;
import use_case.add_child_node.AddChildNodeInteractor;
import use_case.ask_question.AskQuestionInputBoundary;
import use_case.ask_question.AskQuestionInteractor;
import use_case.create_topic.CreateTopicInputBoundary;
import use_case.create_topic.CreateTopicInteractor;
import use_case.delete_node.DeleteNodeInputBoundary;
import use_case.delete_node.DeleteNodeInteractor;
import use_case.exceptions.RepositoryException;
import use_case.expand_node.ExpandNodeInputBoundary;
import use_case.expand_node.ExpandNodeInteractor;
import use_case.gateway.ConversationRepository;
import use_case.gateway.LLMGateway;
import use_case.gateway.SettingsGateway;
import use_case.gateway.StorageSession;
import use_case.gateway.TopicRepository;
import use_case.load_topic.LoadTopicInputBoundary;
import use_case.load_topic.LoadTopicInteractor;
import use_case.open_conversation.OpenConversationInputBoundary;
import use_case.open_conversation.OpenConversationInteractor;
import use_case.open_node.OpenNodeInputBoundary;
import use_case.open_node.OpenNodeInteractor;
import use_case.regenerate_overview.RegenerateOverviewInputBoundary;
import use_case.regenerate_overview.RegenerateOverviewInteractor;
import use_case.rename_node.RenameNodeInputBoundary;
import use_case.rename_node.RenameNodeInteractor;
import use_case.settings.SettingsInputBoundary;
import use_case.settings.SettingsInteractor;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.TitleOverviewContextBuilder;
import use_case.startup.StartupInteractor;
import use_case.toggle_mastery.ToggleMasteryInputBoundary;
import use_case.toggle_mastery.ToggleMasteryInteractor;
import view.ConceptActions;
import view.ConversationView;
import view.GraphView;
import view.MainWindow;
import view.NodeDetailView;
import view.SettingsDialog;
import view.StartupView;

/**
 * The composition root: creates every shared object once and connects each
 * use case's presenter, interactor and controller. It has no logic of its own.
 *
 * <p>Call the {@code add…UseCase()} methods, then the {@code add…View()}
 * methods (each view needs its use cases' controllers), then
 * {@link #addMainWindow(Runnable)} and {@link #build()}; once the window is
 * showing, call {@link #start()}. Topics and conversations are kept in one
 * SQLite database, shared by both repositories; each repository call opens
 * and closes its own connection, so there is no connection to close on exit.
 *
 * <p>Every use case but UC-14 runs on one background thread (see
 * {@link BackgroundUseCases}); call {@link #shutdown()} on exit to stop it.
 * UC-14 stays on the JavaFX thread, since the lock must be released
 * synchronously when the app closes.
 */
public class AppBuilder {

    /** The folder that holds the user's data. */
    private static final Path HOME = Path.of(System.getProperty("user.home"), ".irminsul");
    /** The SQLite database holding every topic and conversation. */
    private static final Path DATABASE_FILE = HOME.resolve("irminsul.db");
    /** The lock file that stops two instances from using the data at once. */
    private static final Path LOCK_FILE = HOME.resolve("irminsul.lock");
    /** Shown as a fatal error when the database can't be opened. */
    static final String DATABASE_FAILED = "Irminsul couldn't open your saved topics";
    /** Shown in the notice when a use case fails in a way it didn't report itself. */
    static final String UNEXPECTED_ERROR = "Something went wrong. Please try again.";

    /**
     * The database, or null if it couldn't be opened. Then {@link #start()}
     * shows a fatal error instead of starting, so the repositories below are
     * never used.
     */
    private final SqliteDatabase database = openDatabase();
    /** Where topics are stored. */
    private final TopicRepository topicRepo = new JdbcTopicRepository(database);
    /** Where node conversations are stored. */
    private final ConversationRepository conversationRepo = new JdbcConversationRepository(database);
    /** Holds the lock on the data folder. */
    private final StorageSession storageSession = new FileStorageSession(LOCK_FILE);
    /** Where the provider settings and API key are stored. */
    private final SettingsGateway settingsGateway = new LocalSettingsGateway();
    /** Reads the provider settings from the settings gateway on each request. */
    private final LLMGateway llm = new OpenAiLlmGateway(settingsGateway);

    /** The startup screen's view model. */
    private final StartupViewModel startupVm = new StartupViewModel();
    /** The topic graph's view model. */
    private final TopicViewModel topicVm = new TopicViewModel();
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailVm = new NodeDetailViewModel();
    /** The conversation panel's view model. */
    private final ConversationViewModel conversationVm = new ConversationViewModel();
    /** The settings dialog's view model. */
    private final SettingsViewModel settingsVm = new SettingsViewModel();
    /** Shared by every LLM presenter: Create Topic, Expand, Regenerate and Ask Question. */
    private final NoticeViewModel noticeVm = new NoticeViewModel();
    /** Shows and hides the notice banner. */
    private final NoticeController noticeController = new NoticeController(noticeVm);
    /** Runs every use case but UC-14 off the JavaFX thread; see {@link BackgroundUseCases}. */
    private final BackgroundUseCases background =
            new BackgroundUseCases(error -> noticeController.report(UNEXPECTED_ERROR));

    /** The startup presenter, kept for the settings use case to report through. */
    private StartupPresenter startupPresenter;
    /** Runs UC-14, startup. */
    private StartupController startupController;
    /** Runs UC-11, the settings. */
    private SettingsController settingsController;
    /** Runs UC-1, creating a topic. */
    private CreateTopicController createTopicController;
    /** Runs UC-2, expanding a node. */
    private ExpandNodeController expandNodeController;
    /** Runs UC-3, opening a node. */
    private OpenNodeController openNodeController;
    /** Runs UC-4, regenerating an overview. */
    private RegenerateOverviewController regenerateOverviewController;
    /** Runs UC-5, renaming a node. */
    private RenameNodeController renameNodeController;
    /** Runs UC-6, adding a child. */
    private AddChildNodeController addChildNodeController;
    /** Runs UC-7, deleting a node. */
    private DeleteNodeController deleteNodeController;
    /** Runs UC-8, toggling mastery. */
    private ToggleMasteryController toggleMasteryController;
    /** Runs UC-9, opening a conversation. */
    private OpenConversationController openConversationController;
    /** Runs UC-10, asking a question. */
    private AskQuestionController askQuestionController;
    /** Runs UC-13, loading a saved topic. */
    private LoadTopicController loadTopicController;

    /** The startup screen. */
    private StartupView startupView;
    /** The settings dialog. */
    private SettingsDialog settingsDialog;
    /** The conversation panel. */
    private ConversationView conversationView;
    /** The node actions shared by the graph and the node detail panel. */
    private ConceptActions conceptActions;
    /** The topic graph. */
    private GraphView graphView;
    /** The node detail panel. */
    private NodeDetailView nodeDetailView;
    /** The window that holds every view. */
    private MainWindow mainWindow;

    /**
     * Wires UC-14, starting the workspace and holding the instance lock.
     *
     * @return this builder
     */
    public AppBuilder addStartupUseCase() {
        startupPresenter = new StartupPresenter(startupVm);
        StartupInteractor interactor = new StartupInteractor(storageSession, startupPresenter, topicRepo);
        startupController = new StartupController(interactor);
        return this;
    }

    /**
     * Wires UC-11, configuring the LLM provider.
     *
     * @return this builder
     */
    public AppBuilder addSettingsUseCase() {
        SettingsPresenter presenter = new SettingsPresenter(settingsVm);
        SettingsInteractor interactor = new SettingsInteractor(settingsGateway, presenter);
        settingsController = new SettingsController(background.wrap(SettingsInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-1, creating a topic from a root concept.
     *
     * @return this builder
     */
    public AppBuilder addCreateTopicUseCase() {
        CreateTopicPresenter presenter = new CreateTopicPresenter(topicVm, nodeDetailVm, conversationVm,
                startupVm, noticeVm);
        CreateTopicInteractor interactor = new CreateTopicInteractor(topicRepo, llm, presenter);
        createTopicController = new CreateTopicController(background.wrap(CreateTopicInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-2, expanding a concept node by one level.
     *
     * @return this builder
     */
    public AppBuilder addExpandNodeUseCase() {
        ExpandNodePresenter presenter = new ExpandNodePresenter(topicVm, nodeDetailVm, noticeVm);
        ExpandNodeInteractor interactor = new ExpandNodeInteractor(topicRepo, llm, presenter);
        expandNodeController = new ExpandNodeController(background.wrap(ExpandNodeInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-3, opening a concept node.
     *
     * @return this builder
     */
    public AppBuilder addOpenNodeUseCase() {
        OpenNodePresenter presenter = new OpenNodePresenter(nodeDetailVm, topicVm);
        OpenNodeInteractor interactor = new OpenNodeInteractor(topicRepo, presenter);
        openNodeController = new OpenNodeController(background.wrap(OpenNodeInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-4, regenerating a concept's overview. The LLM is told the
     * node's title and its children's titles, not the old overview.
     *
     * @return this builder
     */
    public AppBuilder addRegenerateOverviewUseCase() {
        RegenerateOverviewPresenter presenter = new RegenerateOverviewPresenter(nodeDetailVm, topicVm, noticeVm);
        RegenerateOverviewInteractor interactor = new RegenerateOverviewInteractor(topicRepo, llm,
                new ChildTitlesContextBuilder(), presenter);
        RegenerateOverviewInputBoundary inBackground =
                background.wrap(RegenerateOverviewInputBoundary.class, interactor);
        regenerateOverviewController = new RegenerateOverviewController(inBackground);
        return this;
    }

    /**
     * Wires UC-5, renaming a concept node.
     *
     * @return this builder
     */
    public AppBuilder addRenameNodeUseCase() {
        RenameNodePresenter presenter = new RenameNodePresenter(topicVm, nodeDetailVm);
        RenameNodeInteractor interactor = new RenameNodeInteractor(topicRepo, presenter);
        renameNodeController = new RenameNodeController(background.wrap(RenameNodeInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-6, adding a child concept by hand.
     *
     * @return this builder
     */
    public AppBuilder addAddChildNodeUseCase() {
        AddChildNodePresenter presenter = new AddChildNodePresenter(topicVm, nodeDetailVm);
        AddChildNodeInteractor interactor = new AddChildNodeInteractor(topicRepo, presenter);
        AddChildNodeInputBoundary inBackground = background.wrap(AddChildNodeInputBoundary.class, interactor);
        addChildNodeController = new AddChildNodeController(inBackground);
        return this;
    }

    /**
     * Wires UC-7, deleting a concept node.
     *
     * @return this builder
     */
    public AppBuilder addDeleteNodeUseCase() {
        DeleteNodePresenter presenter = new DeleteNodePresenter(topicVm, nodeDetailVm, conversationVm);
        DeleteNodeInteractor interactor = new DeleteNodeInteractor(topicRepo, presenter);
        deleteNodeController = new DeleteNodeController(background.wrap(DeleteNodeInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-8, toggling a concept node's mastery.
     *
     * @return this builder
     */
    public AppBuilder addToggleMasteryUseCase() {
        ToggleMasteryPresenter presenter = new ToggleMasteryPresenter(nodeDetailVm, topicVm);
        ToggleMasteryInteractor interactor = new ToggleMasteryInteractor(topicRepo, presenter);
        ToggleMasteryInputBoundary inBackground = background.wrap(ToggleMasteryInputBoundary.class, interactor);
        toggleMasteryController = new ToggleMasteryController(inBackground);
        return this;
    }

    /**
     * Wires UC-9, opening a node's conversation.
     *
     * @return this builder
     */
    public AppBuilder addOpenConversationUseCase() {
        OpenConversationPresenter presenter = new OpenConversationPresenter(conversationVm);
        OpenConversationInteractor interactor = new OpenConversationInteractor(conversationRepo, presenter);
        OpenConversationInputBoundary inBackground =
                background.wrap(OpenConversationInputBoundary.class, interactor);
        openConversationController = new OpenConversationController(inBackground);
        return this;
    }

    /**
     * Wires UC-10, asking a follow-up question. The LLM is told the node's
     * title and overview.
     *
     * @return this builder
     */
    public AppBuilder addAskQuestionUseCase() {
        AskQuestionPresenter presenter = new AskQuestionPresenter(conversationVm, noticeVm);
        AskQuestionInteractor interactor = new AskQuestionInteractor(topicRepo, conversationRepo, llm,
                new TitleOverviewContextBuilder(), presenter);
        askQuestionController = new AskQuestionController(background.wrap(AskQuestionInputBoundary.class, interactor));
        return this;
    }

    /**
     * Wires UC-13, loading a saved topic.
     *
     * @return this builder
     */
    public AppBuilder addLoadTopicUseCase() {
        LoadTopicPresenter presenter = new LoadTopicPresenter(startupVm, topicVm, nodeDetailVm, conversationVm);
        LoadTopicInteractor interactor = new LoadTopicInteractor(presenter, topicRepo);
        loadTopicController = new LoadTopicController(background.wrap(LoadTopicInputBoundary.class, interactor));
        return this;
    }

    /**
     * Creates the launcher. Needs {@link #addCreateTopicUseCase()}.
     *
     * @return this builder
     */
    public AppBuilder addStartupView() {
        startupView = new StartupView(startupVm, noticeVm, createTopicController);
        return this;
    }

    /**
     * Creates the settings dialog. Needs {@link #addSettingsUseCase()}.
     *
     * @return this builder
     */
    public AppBuilder addSettingsView() {
        settingsDialog = new SettingsDialog(settingsVm, settingsController);
        return this;
    }

    /**
     * Creates the conversation screen. Needs {@link #addAskQuestionUseCase()}.
     *
     * @return this builder
     */
    public AppBuilder addConversationView() {
        conversationView = new ConversationView(conversationVm, topicVm, noticeVm, askQuestionController,
                background::afterQueued);
        return this;
    }

    /**
     * Creates the graph screen. Needs the Expand, Regenerate, Rename, Add
     * Child, Delete and Toggle Mastery use cases.
     *
     * @return this builder
     */
    public AppBuilder addGraphView() {
        graphView = new GraphView(topicVm, nodeDetailVm, conceptActions());
        return this;
    }

    /**
     * Creates the node detail screen. Needs the same use cases as
     * {@link #addGraphView()}.
     *
     * @return this builder
     */
    public AppBuilder addNodeDetailView() {
        nodeDetailView = new NodeDetailView(nodeDetailVm, topicVm, conceptActions());
        return this;
    }

    /**
     * Returns the actions on a concept shared by the graph and node detail,
     * creating them the first time.
     *
     * @return the concept actions
     */
    private ConceptActions conceptActions() {
        if (conceptActions == null) {
            conceptActions = new ConceptActions(topicVm, expandNodeController, regenerateOverviewController,
                    renameNodeController, addChildNodeController, deleteNodeController, toggleMasteryController,
                    background::afterQueued);
        }
        return conceptActions;
    }

    /**
     * Creates the main window around the views and connects the graph's and
     * the back buttons' hooks to it. Needs every other view, and the Load
     * Topic, Open Node and Open Conversation use cases.
     *
     * @param onExit shuts the app down; called after a fatal startup error
     * @return this builder
     */
    public AppBuilder addMainWindow(Runnable onExit) {
        mainWindow = new MainWindow(startupVm, topicVm, nodeDetailVm, conversationVm, noticeVm,
                loadTopicController, openNodeController, openConversationController, noticeController,
                startupView, graphView, nodeDetailView, conversationView, settingsDialog, onExit);
        conceptActions.setHost(mainWindow);
        graphView.setOnOpenNode(mainWindow::openNode);
        nodeDetailView.setOnOpenNode(mainWindow::openNode);
        nodeDetailView.setOnBack(mainWindow::showGraph);
        conversationView.setOnBack(mainWindow::showGraph);
        return this;
    }

    /**
     * Finishes building. Returns the builder, whose getters give the main
     * window, the controllers and the view models.
     *
     * @return this builder
     */
    public AppBuilder build() {
        return this;
    }

    /**
     * Returns the main window.
     *
     * @return the main window, or null if {@link #addMainWindow(Runnable)} was not called
     */
    public MainWindow getMainWindow() {
        return mainWindow;
    }

    /**
     * Starts the app (UC-14): takes the instance lock and lists the saved
     * topics. If the database couldn't be opened, shows that as a fatal error
     * instead, since nothing works without it. Call it once the window is
     * showing, after {@link #build()}.
     */
    public void start() {
        if (database == null) {
            startupPresenter.prepareFailView(DATABASE_FAILED);
        } else {
            startupController.start();
        }
    }

    /**
     * Stops the background use-case thread. Use cases still queued never run.
     */
    public void shutdown() {
        background.shutdown();
    }

    /**
     * Opens the database file, creating its tables the first time.
     *
     * @return the database, or null if it can't be opened
     */
    private static SqliteDatabase openDatabase() {
        try {
            return new SqliteDatabase(DATABASE_FILE);
        } catch (RepositoryException e) {
            System.err.println("Couldn't open the database: " + e.getMessage());
            return null;
        }
    }

    /**
     * Returns the controller of UC-14.
     *
     * @return the startup controller, or null if {@link #addStartupUseCase()} was not called
     */
    public StartupController getStartupController() {
        return startupController;
    }

    /**
     * Returns the controller of UC-11.
     *
     * @return the settings controller, or null if {@link #addSettingsUseCase()} was not called
     */
    public SettingsController getSettingsController() {
        return settingsController;
    }

    /**
     * Returns the controller of UC-1.
     *
     * @return the create-topic controller, or null if {@link #addCreateTopicUseCase()} was not called
     */
    public CreateTopicController getCreateTopicController() {
        return createTopicController;
    }

    /**
     * Returns the controller of UC-2.
     *
     * @return the expand-node controller, or null if {@link #addExpandNodeUseCase()} was not called
     */
    public ExpandNodeController getExpandNodeController() {
        return expandNodeController;
    }

    /**
     * Returns the controller of UC-3.
     *
     * @return the open-node controller, or null if {@link #addOpenNodeUseCase()} was not called
     */
    public OpenNodeController getOpenNodeController() {
        return openNodeController;
    }

    /**
     * Returns the controller of UC-4.
     *
     * @return the regenerate-overview controller, or null if
     *         {@link #addRegenerateOverviewUseCase()} was not called
     */
    public RegenerateOverviewController getRegenerateOverviewController() {
        return regenerateOverviewController;
    }

    /**
     * Returns the controller of UC-5.
     *
     * @return the rename-node controller, or null if {@link #addRenameNodeUseCase()} was not called
     */
    public RenameNodeController getRenameNodeController() {
        return renameNodeController;
    }

    /**
     * Returns the controller of UC-6.
     *
     * @return the add-child controller, or null if {@link #addAddChildNodeUseCase()} was not called
     */
    public AddChildNodeController getAddChildNodeController() {
        return addChildNodeController;
    }

    /**
     * Returns the controller of UC-7.
     *
     * @return the delete-node controller, or null if {@link #addDeleteNodeUseCase()} was not called
     */
    public DeleteNodeController getDeleteNodeController() {
        return deleteNodeController;
    }

    /**
     * Returns the controller of UC-8.
     *
     * @return the toggle-mastery controller, or null if {@link #addToggleMasteryUseCase()} was not called
     */
    public ToggleMasteryController getToggleMasteryController() {
        return toggleMasteryController;
    }

    /**
     * Returns the controller of UC-9.
     *
     * @return the open-conversation controller, or null if
     *         {@link #addOpenConversationUseCase()} was not called
     */
    public OpenConversationController getOpenConversationController() {
        return openConversationController;
    }

    /**
     * Returns the controller of UC-10.
     *
     * @return the ask-question controller, or null if {@link #addAskQuestionUseCase()} was not called
     */
    public AskQuestionController getAskQuestionController() {
        return askQuestionController;
    }

    /**
     * Returns the controller of UC-13.
     *
     * @return the load-topic controller, or null if {@link #addLoadTopicUseCase()} was not called
     */
    public LoadTopicController getLoadTopicController() {
        return loadTopicController;
    }

    /**
     * Returns the controller that clears the shared notice.
     *
     * @return the notice controller
     */
    public NoticeController getNoticeController() {
        return noticeController;
    }

    /**
     * Returns the launcher's view model.
     *
     * @return the startup view model
     */
    public StartupViewModel getStartupViewModel() {
        return startupVm;
    }

    /**
     * Returns the graph's view model.
     *
     * @return the topic view model
     */
    public TopicViewModel getTopicViewModel() {
        return topicVm;
    }

    /**
     * Returns the node detail panel's view model.
     *
     * @return the node detail view model
     */
    public NodeDetailViewModel getNodeDetailViewModel() {
        return nodeDetailVm;
    }

    /**
     * Returns the conversation panel's view model.
     *
     * @return the conversation view model
     */
    public ConversationViewModel getConversationViewModel() {
        return conversationVm;
    }

    /**
     * Returns the settings screen's view model.
     *
     * @return the settings view model
     */
    public SettingsViewModel getSettingsViewModel() {
        return settingsVm;
    }

    /**
     * Returns the shared notice's view model.
     *
     * @return the notice view model
     */
    public NoticeViewModel getNoticeViewModel() {
        return noticeVm;
    }
}
