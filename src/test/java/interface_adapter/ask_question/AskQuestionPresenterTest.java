package interface_adapter.ask_question;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import use_case.ask_question.AskQuestionOutputData;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;

/** Tests for {@link AskQuestionPresenter}: what the conversation panel shows after UC-10. */
class AskQuestionPresenterTest {

    /** The time of the first message. */
    private static final Instant T = Instant.parse("2026-11-29T10:00:00Z");
    /** A message from an earlier exchange. */
    private static final MessageDto EARLIER = new MessageDto("USER", "Is Z a group?", T);
    /** The user's new question. */
    private static final MessageDto QUESTION = new MessageDto("USER", "Why?", T.plusSeconds(1));
    /** The assistant's answer. */
    private static final MessageDto ANSWER = new MessageDto("ASSISTANT", "Because.", T.plusSeconds(2));

    /** The conversation panel's view model. */
    private ConversationViewModel conversationVm;
    /** The notice banner's view model. */
    private NoticeViewModel noticeVm;
    /** The presenter under test. */
    private AskQuestionPresenter presenter;

    /** Opens the conversation of node n, which has one earlier message. */
    @BeforeEach
    void setUp() {
        conversationVm = new ConversationViewModel();
        ConversationDto open = new ConversationDto("n", List.of(EARLIER));
        conversationVm.setState(ConversationViewState.empty().withConversation(open));
        noticeVm = new NoticeViewModel();
        presenter = new AskQuestionPresenter(conversationVm, noticeVm);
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
    }

    /** Without an LLM provider the notice offers the settings screen; the conversation is left alone. */
    @Test
    void missingSettingsShowsNoticeAndLeavesConversationAlone() {
        ConversationViewState before = conversationVm.getState();

        presenter.prepareMissingSettingsView();

        assertTrue(noticeVm.getState().offerSettings());
        assertEquals(NoticeViewState.empty().withMissingSettings(), noticeVm.getState());
        assertEquals(before, conversationVm.getState());
    }
}
