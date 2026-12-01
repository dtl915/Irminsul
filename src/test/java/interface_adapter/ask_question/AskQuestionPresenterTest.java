package interface_adapter.ask_question;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import use_case.ask_question.AskQuestionOutputData;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;

/** Tests for {@link AskQuestionPresenter}: what the conversation panel shows after UC-10. */
class AskQuestionPresenterTest {

    private static final Instant T = Instant.parse("2026-11-29T10:00:00Z");
    private static final MessageDto EARLIER = new MessageDto("USER", "Is Z a group?", T);
    private static final MessageDto QUESTION = new MessageDto("USER", "Why?", T.plusSeconds(1));
    private static final MessageDto ANSWER = new MessageDto("ASSISTANT", "Because.", T.plusSeconds(2));

    private ConversationViewModel conversationVm;
    private ViewManagerModel viewManager;
    private AskQuestionPresenter presenter;

    /** Opens the conversation of node n, which has one earlier message, on the graph screen. */
    @BeforeEach
    void setUp() {
        conversationVm = new ConversationViewModel();
        ConversationDto open = new ConversationDto("n", List.of(EARLIER));
        conversationVm.setState(ConversationViewState.empty().withConversation(open));
        viewManager = new ViewManagerModel();
        viewManager.setState(ViewManagerModel.GRAPH);
        presenter = new AskQuestionPresenter(conversationVm, viewManager);
    }

    /** On success the question and then the answer appear after the earlier messages. */
    @Test
    void successAppendsQuestionThenAnswer() {
        presenter.prepareSuccessView(new AskQuestionOutputData("n", QUESTION, ANSWER));

        ConversationDto shown = conversationVm.getState().conversation();
        assertEquals("n", shown.nodeId());
        assertEquals(List.of(EARLIER, QUESTION, ANSWER), shown.messages());
    }

    /** On success an earlier error is cleared. */
    @Test
    void successClearsPreviousError() {
        presenter.prepareFailView("Couldn't get an answer");

        presenter.prepareSuccessView(new AskQuestionOutputData("n", QUESTION, ANSWER));

        assertNull(conversationVm.getState().errorMessage());
    }

    /** If another node's conversation is open by the time the answer arrives, the panel is left alone. */
    @Test
    void successForAnotherNodeLeavesPanelAlone() {
        ConversationViewState before = conversationVm.getState();

        presenter.prepareSuccessView(new AskQuestionOutputData("other", QUESTION, ANSWER));

        assertEquals(before, conversationVm.getState());
    }

    /** If no conversation is open, nothing is shown and nothing breaks. */
    @Test
    void successWithNoOpenConversationLeavesPanelEmpty() {
        conversationVm.setState(ConversationViewState.empty());

        presenter.prepareSuccessView(new AskQuestionOutputData("n", QUESTION, ANSWER));

        assertEquals(ConversationViewState.empty(), conversationVm.getState());
    }

    /** On failure the error is shown and the earlier messages stay. */
    @Test
    void failShowsErrorAndKeepsMessages() {
        presenter.prepareFailView("Couldn't get an answer");

        assertEquals("Couldn't get an answer", conversationVm.getState().errorMessage());
        assertEquals(List.of(EARLIER), conversationVm.getState().conversation().messages());
        assertEquals(ViewManagerModel.GRAPH, viewManager.getState());
    }

    /** Without an LLM provider the settings screen is opened. */
    @Test
    void missingSettingsOpensSettingsScreen() {
        presenter.prepareMissingSettingsView();

        assertEquals(ViewManagerModel.SETTINGS, viewManager.getState());
    }
}
