package view;

import java.beans.PropertyChangeEvent;

import interface_adapter.create_topic.CreateTopicController;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.startup.StartupViewModel;
import interface_adapter.view_model.startup.StartupViewState;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import view.components.Icons;
import view.components.LoadingIndicator;

/**
 * The launcher (UC-1 and UC-14; storyboard frames 01, 02 and 05): a heading,
 * a subtitle and one input for a new root concept. Submitting it calls
 * {@link CreateTopicController}; while the request runs, the input is
 * disabled and a loading card says what is being created.
 *
 * <p>The loading card is view-local: it ends at the request's result, which
 * is a change of the {@link StartupViewModel} (the topic was created, so its
 * error is cleared, or a non-fatal error was set) or of the
 * {@link NoticeViewModel} (no LLM provider is set). The text stays in the
 * input after an error and is cleared after a success. Errors themselves are
 * shown by the main window, above whichever screen is visible.
 */
public class StartupView extends VBox {

    /** The size of the send icon, in pixels. */
    private static final double BUTTON_ICON_SIZE = 20;
    /** The size of the chat icon in the input, in pixels. */
    private static final double INPUT_ICON_SIZE = 22;
    /** The space between the input's parts. */
    private static final double SPACING = 12;
    /** The width of the input. */
    private static final double INPUT_WIDTH = 760;
    /** The space between the parts of the loading card. */
    private static final double LOADING_SPACING = 14;
    /** The size of the loading card's spinner, in pixels. */
    private static final double LOADING_SPINNER_SIZE = 52;
    /** The width of the loading card. */
    private static final double LOADING_WIDTH = 600;
    /** The size of the logo, in pixels. */
    private static final double LOGO_SIZE = 96;
    /** The space under the logo. */
    private static final double GAP_UNDER_LOGO = 30;
    /** The space under the heading. */
    private static final double GAP_UNDER_HEADING = 12;
    /** The space under the subtitle. */
    private static final double GAP_UNDER_SUBTITLE = 44;
    /** The space under the input. */
    private static final double GAP_UNDER_INPUT = 36;

    /** Runs UC-1, creating a topic. */
    private final CreateTopicController createTopicController;
    /** Where the user types the root concept. */
    private final TextField input = new TextField();
    /** Creates the topic. */
    private final Button send = new Button();
    /** The input and its buttons. */
    private final HBox inputPill;
    /** Shown while the topic is being created. */
    private final VBox loadingCard;
    /** The loading card's title, which names the concept. */
    private final Label loadingTitle = new Label();
    /** Whether a topic is being created. */
    private boolean creating;

    /**
     * Creates the launcher and starts listening to its view models.
     *
     * @param startupVm             the launcher's view model
     * @param noticeVm              the shared notice, which reports a missing provider
     * @param createTopicController starts UC-1 with the typed concept
     */
    public StartupView(StartupViewModel startupVm, NoticeViewModel noticeVm,
            CreateTopicController createTopicController) {
        this.createTopicController = createTopicController;
        getStyleClass().add("launcher");
        setAlignment(Pos.CENTER);
        setSpacing(0);
        setFillWidth(false);

        Label heading = new Label("What concept would you like to explore?");
        heading.getStyleClass().add("launcher-heading");
        Label subtitle = new Label("Irminsul builds a concept graph of prerequisites and sub-concepts for any topic.");
        subtitle.getStyleClass().add("launcher-subtitle");

        input.setPromptText("Enter a concept, e.g. Machine Learning");
        input.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                submit();
            }
        });
        HBox.setHgrow(input, Priority.ALWAYS);
        send.getStyleClass().add("send-button");
        send.setGraphic(Icons.icon(Icons.Shape.SEND, BUTTON_ICON_SIZE));
        send.setOnAction(event -> submit());
        inputPill = new HBox(SPACING, Icons.icon(Icons.Shape.CHAT, INPUT_ICON_SIZE), input, send);
        inputPill.getStyleClass().add("input-pill");
        inputPill.setAlignment(Pos.CENTER_LEFT);
        inputPill.setPrefWidth(INPUT_WIDTH);

        loadingTitle.getStyleClass().add("loading-title");
        Label loadingSubtitle = new Label("Generating the overview, prerequisites and sub-concepts.");
        loadingSubtitle.getStyleClass().add("loading-subtitle");
        LoadingIndicator spinner = new LoadingIndicator(LOADING_SPINNER_SIZE);
        loadingCard = new VBox(LOADING_SPACING, spinner, loadingTitle, loadingSubtitle);
        loadingCard.getStyleClass().add("loading-card");
        loadingCard.setAlignment(Pos.CENTER);
        loadingCard.setPrefWidth(LOADING_WIDTH);

        getChildren().addAll(Icons.logo(LOGO_SIZE), gap(GAP_UNDER_LOGO), heading, gap(GAP_UNDER_HEADING), subtitle,
                gap(GAP_UNDER_SUBTITLE), inputPill, gap(GAP_UNDER_INPUT), loadingCard);
        showLoading(false);

        startupVm.addPropertyChangeListener(event -> Platform.runLater(() -> onStartupChanged(event)));
        noticeVm.addPropertyChangeListener(event -> Platform.runLater(this::onNoticeChanged));
    }

    /** Moves the keyboard focus to the input, for when the launcher is shown. */
    public void focusInput() {
        if (!creating) {
            input.requestFocus();
        }
    }

    /** Asks for a new topic with the typed concept, unless a request is running. */
    private void submit() {
        if (creating) {
            return;
        }
        String title = input.getText();
        loadingTitle.setText("Creating “" + title.strip() + "”…");
        showLoading(true);
        try {
            createTopicController.execute(title);
        } catch (RuntimeException e) {
            showLoading(false);
            throw e;
        }
    }

    /**
     * Ends the loading state at the request's result: a success clears the
     * non-fatal error, so the input is cleared too; an error keeps the text.
     *
     * @param event the change of the launcher's state
     */
    private void onStartupChanged(PropertyChangeEvent event) {
        if (!creating) {
            return;
        }
        StartupViewState state = (StartupViewState) event.getNewValue();
        showLoading(false);
        if (state.nonFatalErrorMessage() == null) {
            input.clear();
        }
    }

    /** Ends the loading state when the request reports a missing provider; the text stays. */
    private void onNoticeChanged() {
        if (creating) {
            showLoading(false);
        }
    }

    /**
     * Switches the topic input and loading card between waiting and ready.
     *
     * @param loading true while a topic is being created
     */
    private void showLoading(boolean loading) {
        creating = loading;
        input.setDisable(loading);
        send.setDisable(loading);
        if (loading) {
            inputPill.getStyleClass().add("busy");
        } else {
            inputPill.getStyleClass().remove("busy");
        }
        loadingCard.setVisible(loading);
        loadingCard.setManaged(loading);
    }

    private static Region gap(double height) {
        Region gap = new Region();
        gap.setMinHeight(height);
        gap.setPrefHeight(height);
        return gap;
    }
}
