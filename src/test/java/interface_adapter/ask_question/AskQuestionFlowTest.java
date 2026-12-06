package interface_adapter.ask_question;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Message;
import entity.Topic;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import use_case.ask_question.AskQuestionInteractor;
import use_case.gateway.FakeLLMGateway;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;
import use_case.share.TitleOverviewContextBuilder;

/** Controller -> interactor -> presenter -> view model for UC-10, with in-memory repositories. */
class AskQuestionFlowTest {

    /** The conversation repository the use case uses. */
    private InMemoryConversationRepository conversations;
    /** Stands in for the LLM. */
    private FakeLLMGateway llm;
    /** The conversation panel's view model. */
    private ConversationViewModel conversationVm;
    /** The notice banner's view model. */
    private NoticeViewModel noticeVm;
    /** Starts the use case, as the view would. */
    private AskQuestionController controller;
    /** The node the conversation is about. */
    private String nodeId;

    /** Saves a one-node topic and opens the node's empty conversation, as UC-9 would. */
    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        InMemoryTopicRepository topics = new InMemoryTopicRepository(conversations);
        ConceptNode root = new ConceptNode("Recursion");
        root.setOverview("A function that calls itself.");
        topics.save(new Topic("Recursion", root));
        nodeId = root.getId();

        conversationVm = new ConversationViewModel();
        ConversationDto empty = new ConversationDto(nodeId, List.of());
        conversationVm.setState(ConversationViewState.empty().withConversation(empty));
        noticeVm = new NoticeViewModel();

        llm = new FakeLLMGateway();
        AskQuestionPresenter presenter = new AskQuestionPresenter(conversationVm, noticeVm);
        AskQuestionInteractor interactor = new AskQuestionInteractor(topics, conversations, llm,
                new TitleOverviewContextBuilder(), presenter);
        controller = new AskQuestionController(interactor);
    }

    /** The new turn appears in the open conversation and is saved, question first. */
    @Test
    void questionAndAnswerAreShownAndSaved() {
        llm.setAnswer("It needs a base case.");

        controller.execute(nodeId, "When does it stop?");

        List<MessageDto> shown = conversationVm.getState().conversation().messages();
        assertEquals("When does it stop?", shown.get(0).content());
        assertEquals("It needs a base case.", shown.get(1).content());
        assertNull(conversationVm.getState().errorMessage());

        List<Message> saved = conversations.loadConversation(nodeId).getMessages();
        assertEquals(2, saved.size());
        assertEquals(Message.Role.USER, saved.get(0).role());
        assertEquals(Message.Role.ASSISTANT, saved.get(1).role());
    }

    /** When the LLM fails, the panel shows an error and nothing is saved. */
    @Test
    void serviceFailureShowsErrorAndSavesNothing() {
        llm.failWithLlmError();

        controller.execute(nodeId, "When does it stop?");

        assertEquals("Couldn't get an answer", conversationVm.getState().errorMessage());
        assertEquals(List.of(), conversationVm.getState().conversation().messages());
        assertEquals(List.of(), conversations.loadConversation(nodeId).getMessages());
    }

    /** A blank question shows an error without calling the LLM. */
    @Test
    void blankQuestionShowsError() {
        controller.execute(nodeId, "   ");

        assertEquals("Question can't be empty", conversationVm.getState().errorMessage());
        assertEquals(List.of(), llm.calls());
    }

    /** Without an LLM provider the notice offers the settings screen. */
    @Test
    void missingSettingsShowsNotice() {
        llm.failWithMissingSettings();

        controller.execute(nodeId, "When does it stop?");

        assertEquals(NoticeViewState.empty().withMissingSettings(), noticeVm.getState());
    }
}
