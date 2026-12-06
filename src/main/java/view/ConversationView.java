package view;

import java.util.List;
import java.util.function.Consumer;

import interface_adapter.ask_question.AskQuestionController;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import use_case.share.MessageDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import view.components.Icons;
import view.components.MarkdownRenderer;
import view.components.MarkdownView;
import view.components.MessageBanner;

/**
 * The conversation screen of one concept (UC-9 and UC-10; storyboard frames
 * 11, 14 and 15): the messages, oldest first, with the user's on the right and
 * the assistant's on the left, then an input to ask a follow-up question.
 * Every message is shown as Markdown with LaTeX; the whole thread is one page
 * in a {@link MarkdownView}.
 *
 * <p>While a question is being answered, the question is shown as a pending
 * bubble followed by "Thinking…". This pending state is view-local: the view
 * model has no field for it. A failure ends it at once: an error in the
 * conversation, or a notice (such as a missing provider), puts the question
 * back into the input. Otherwise it ends once the request has finished, when
 * the real turn has replaced the bubble.
 *
 * <p>The main window chooses the node with {@link #setNode(String)} before
 * opening the conversation, and handles the back button; this view never
 * switches screens.
 */
public class ConversationView extends BorderPane {

    /** The size of the icons on buttons, in pixels. */
    private static final double BUTTON_ICON_SIZE = 20;
    /** The size of the chat icon in the input, in pixels. */
    private static final double INPUT_ICON_SIZE = 22;
    /** The space between the back button and the titles. */
    private static final double HEADER_SPACING = 18;
    /** The space between the eyebrow and the title. */
    private static final double TITLE_SPACING = 2;
    /** The space at each side of the thread. */
    private static final double THREAD_SIDE_MARGIN = 32;
    /** The space between the input's parts, and above the input. */
    private static final double SPACING = 12;

    /** Inline SVG of the user's avatar, on the 24×24 grid. */
    private static final String USER_AVATAR = svg("<path d=\"M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"
            + "M8 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0\"/>");
    /** Inline SVG of the assistant's avatar: the logo. */
    private static final String ASSISTANT_AVATAR = "<svg viewBox=\"0 0 24 24\" class=\"logo\">"
            + "<path d=\"M12 20.5V9.5M12 13.5 7 8.5M12 13.5l5-5M8.5 20.5h7\"/>"
            + "<circle cx=\"6.5\" cy=\"7.5\" r=\"2\"/><circle cx=\"12\" cy=\"6.5\" r=\"2\"/>"
            + "<circle cx=\"17.5\" cy=\"7.5\" r=\"2\"/></svg>";
    /** The chat icon, as inline SVG. */
    private static final String CHAT_ICON = svg("<path d=\"M7.9 20A9 9 0 1 0 4 16.1L2 22z\"/>");

    /** The conversation panel's view model. */
    private final ConversationViewModel conversationVm;
    /** The topic graph's view model, for the node's title. */
    private final TopicViewModel topicVm;
    /** Sends the user's questions. */
    private final AskQuestionController askQuestionController;
    /** Shows the messages. */
    private final MarkdownView thread = new MarkdownView("/view/web/conversation.css");
    /** The node's title. */
    private final Label title = new Label();
    /** Where the user types a question. */
    private final TextField input = new TextField();
    /** Sends the question. */
    private final Button send = new Button();
    /** Shows a failed question's error. */
    private final MessageBanner errorBanner = new MessageBanner();
    /** Runs a task after the use cases already queued have finished. */
    private final Consumer<Runnable> afterUseCases;
    /** Called when the user goes back to the node. */
    private Runnable onBack = () -> { };
    /** The id of the node the conversation is about. */
    private String nodeId;
    /** The question being answered, or null if none is. */
    private String pendingQuestion;

    /**
     * Creates the screen and starts listening to its view models.
     *
     * @param conversationVm        the conversation's view model
     * @param topicVm               the graph's view model, for the concept's title
     * @param noticeVm              the shared notice, which reports a missing provider
     * @param askQuestionController starts UC-10 with the typed question
     * @param afterUseCases         runs a task once the use cases queued so far
     *                              have finished, on any thread
     */
    public ConversationView(ConversationViewModel conversationVm, TopicViewModel topicVm, NoticeViewModel noticeVm,
            AskQuestionController askQuestionController, Consumer<Runnable> afterUseCases) {
        this.afterUseCases = afterUseCases;
        this.conversationVm = conversationVm;
        this.topicVm = topicVm;
        this.askQuestionController = askQuestionController;
        getStyleClass().add("conversation-screen");

        Button back = new Button();
        back.getStyleClass().add("back-button");
        back.setGraphic(Icons.icon(Icons.Shape.BACK, BUTTON_ICON_SIZE));
        back.setOnAction(event -> onBack.run());
        Label eyebrow = new Label("Conversation");
        eyebrow.getStyleClass().add("screen-eyebrow");
        title.getStyleClass().add("screen-title");
        HBox header = new HBox(HEADER_SPACING, back, new VBox(TITLE_SPACING, eyebrow, title));
        header.getStyleClass().add("screen-header");
        header.setAlignment(Pos.CENTER_LEFT);
        setTop(header);

        thread.setScrollToEnd(true);
        BorderPane.setMargin(thread, new Insets(0, THREAD_SIDE_MARGIN, 0, THREAD_SIDE_MARGIN));
        setCenter(thread);

        input.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                ask();
            }
        });
        HBox.setHgrow(input, Priority.ALWAYS);
        send.getStyleClass().add("send-button");
        send.setGraphic(Icons.icon(Icons.Shape.SEND, BUTTON_ICON_SIZE));
        send.setOnAction(event -> ask());
        HBox inputPill = new HBox(SPACING, Icons.icon(Icons.Shape.CHAT, INPUT_ICON_SIZE), input, send);
        inputPill.getStyleClass().add("input-pill");
        inputPill.setAlignment(Pos.CENTER_LEFT);
        VBox bottom = new VBox(SPACING, errorBanner, inputPill);
        bottom.getStyleClass().add("conversation-bottom");
        setBottom(bottom);

        conversationVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onConversationChanged((ConversationViewState) event.getNewValue())));
        topicVm.addPropertyChangeListener(event -> Platform.runLater(this::onTopicChanged));
        noticeVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onNoticeChanged((NoticeViewState) event.getNewValue())));
    }

    /**
     * Chooses the concept whose conversation is shown, before it is opened.
     * Clears the input, any pending question and any error.
     *
     * @param newNodeId the id of the concept
     */
    public void setNode(String newNodeId) {
        nodeId = newNodeId;
        pendingQuestion = null;
        input.clear();
        errorBanner.hide();
        setBusy(false);
        showTitle();
        renderThread();
    }

    /**
     * Sets what the back button does.
     *
     * @param onBack what to do, such as showing the graph
     */
    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    /** Moves the keyboard focus to the input. */
    public void focusInput() {
        input.requestFocus();
    }

    /**
     * Asks a question as if it had been typed, such as one typed on the node
     * detail screen. Call it after {@link #setNode(String)}.
     *
     * @param question the question
     */
    public void ask(String question) {
        input.setText(question);
        ask();
    }

    /** Sends the typed question, unless one is already being answered. */
    private void ask() {
        if (pendingQuestion != null || nodeId == null) {
            return;
        }
        String question = input.getText();
        pendingQuestion = question;
        input.clear();
        errorBanner.hide();
        setBusy(true);
        renderThread();
        try {
            askQuestionController.execute(nodeId, question);
        } catch (RuntimeException e) {
            giveQuestionBack();
            throw e;
        }
        afterUseCases.accept(() -> Platform.runLater(this::endQuestion));
    }

    /** Ends a pending question that no failure ended: its turn is now in the conversation. */
    private void endQuestion() {
        if (pendingQuestion != null) {
            pendingQuestion = null;
            setBusy(false);
            renderThread();
        }
    }

    /**
     * Shows the conversation's new state. On an error, a pending question
     * goes back into the input.
     *
     * @param state the new state
     */
    private void onConversationChanged(ConversationViewState state) {
        if (pendingQuestion != null && state.errorMessage() != null) {
            giveQuestionBack();
        }
        if (state.errorMessage() != null) {
            errorBanner.show(MessageBanner.Kind.ERROR, state.errorMessage());
        } else {
            errorBanner.hide();
        }
        renderThread();
    }

    /**
     * Ends a pending question when the notice reports a missing provider.
     *
     * @param notice the notice's new state
     */
    private void onNoticeChanged(NoticeViewState notice) {
        if (pendingQuestion != null && notice.message() != null) {
            giveQuestionBack();
            renderThread();
        }
    }

    /** Keeps the title (and the empty-state text, which names the concept) up to date. */
    private void onTopicChanged() {
        if (nodeId == null) {
            return;
        }
        showTitle();
        if (messages().isEmpty() && pendingQuestion == null) {
            renderThread();
        }
    }

    /** Removes the pending bubble and puts the question back into the input. */
    private void giveQuestionBack() {
        input.setText(pendingQuestion);
        input.positionCaret(input.getText().length());
        pendingQuestion = null;
        setBusy(false);
    }

    /**
     * Disables the input and send button while an answer is awaited.
     *
     * @param busy true while a question is being answered
     */
    private void setBusy(boolean busy) {
        input.setDisable(busy);
        send.setDisable(busy);
    }

    /** Shows the concept's title in the header and in the input's prompt text. */
    private void showTitle() {
        String conceptTitle = conceptTitle();
        title.setText(conceptTitle);
        input.setPromptText("Ask a follow-up question about " + conceptTitle);
    }

    /**
     * Returns the concept's title from the displayed topic.
     *
     * @return the title, or "this concept" if the topic doesn't show it
     */
    private String conceptTitle() {
        TopicViewState graph = topicVm.getState();
        TopicDto topic = graph.topic();
        if (topic == null || nodeId == null) {
            return "this concept";
        }
        return topic.nodes().stream()
                .filter(node -> node.nodeId().equals(nodeId))
                .map(NodeDto::title)
                .findFirst()
                .orElse("this concept");
    }

    /**
     * Returns the messages shown: those of the chosen concept's conversation.
     *
     * @return the messages, oldest first; empty if another conversation is loaded
     */
    private List<MessageDto> messages() {
        ConversationViewState state = conversationVm.getState();
        if (state.conversation() == null || !state.conversation().nodeId().equals(nodeId)) {
            return List.of();
        }
        return state.conversation().messages();
    }

    /** Rebuilds the thread page: the messages, then any pending question. */
    private void renderThread() {
        List<MessageDto> messages = messages();
        StringBuilder html = new StringBuilder("<div class=\"thread\">");
        if (messages.isEmpty() && pendingQuestion == null) {
            html.append("<div class=\"empty\"><div class=\"empty-icon\">").append(CHAT_ICON).append("</div>")
                    .append("<div class=\"empty-title\">No questions yet.</div>")
                    .append("<div class=\"empty-text\">Ask anything about ")
                    .append(MarkdownRenderer.escape(conceptTitle()))
                    .append(" in the box below.</div></div>");
        }
        for (MessageDto message : messages) {
            if ("USER".equals(message.role())) {
                appendUser(html, MarkdownRenderer.toHtml(message.content()));
            } else {
                appendAssistant(html, MarkdownRenderer.toHtml(message.content()), "");
            }
        }
        if (pendingQuestion != null) {
            appendUser(html, MarkdownRenderer.toHtml(pendingQuestion));
            appendAssistant(html, "<span class=\"spinner\"></span>Thinking…", " thinking");
        }
        html.append("</div>");
        thread.showHtml(html.toString());
    }

    /**
     * Appends the user's chat bubble, with their avatar on the right.
     *
     * @param html the page being built
     * @param body the message, already rendered to HTML
     */
    private static void appendUser(StringBuilder html, String body) {
        html.append("<div class=\"row user\"><div class=\"bubble user markdown\">").append(body)
                .append("</div><div class=\"avatar user\">").append(USER_AVATAR).append("</div></div>");
    }

    /**
     * Appends the assistant's chat bubble, with its avatar on the left.
     *
     * @param html       the page being built
     * @param body       the message, already rendered to HTML
     * @param extraClass extra CSS classes for the bubble, each starting with a space, or empty
     */
    private static void appendAssistant(StringBuilder html, String body, String extraClass) {
        html.append("<div class=\"row assistant\"><div class=\"avatar assistant\">").append(ASSISTANT_AVATAR)
                .append("</div><div class=\"bubble assistant markdown").append(extraClass).append("\">")
                .append(body).append("</div></div>");
    }

    private static String svg(String content) {
        return "<svg viewBox=\"0 0 24 24\" class=\"line\">" + content + "</svg>";
    }
}
