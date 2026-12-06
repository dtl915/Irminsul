package interface_adapter.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.Topic;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.create_topic.CreateTopicInteractor;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;

/** Controller -> interactor -> presenter -> view models for UC-1, with an in-memory repository. */
class CreateTopicFlowTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository topics;
    /** Stands in for the LLM. */
    private FakeLLMGateway llm;
    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** The startup screen's view model. */
    private StartupViewModel startupVm;
    /** The notice banner's view model. */
    private NoticeViewModel noticeVm;
    /** Starts the use case, as the view would. */
    private CreateTopicController controller;

    /** Starts with empty view models and an empty repository. */
    @BeforeEach
    void setUp() {
        topics = new InMemoryTopicRepository(new InMemoryConversationRepository());
        llm = new FakeLLMGateway();
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();
        startupVm = new StartupViewModel();
        noticeVm = new NoticeViewModel();

        CreateTopicPresenter presenter = new CreateTopicPresenter(topicVm, detailVm,
                new ConversationViewModel(), startupVm, noticeVm);
        CreateTopicInteractor interactor = new CreateTopicInteractor(topics, llm, presenter);
        controller = new CreateTopicController(interactor);
    }

    /** The new topic is saved and shown on the graph with its root selected and no node open. */
    @Test
    void newTopicIsSavedAndShown() {
        List<String> prereqs = List.of("Functions");
        List<String> children = List.of("Base case", "Call stack");
        llm.expansions().add(new ExpansionResult("Calls itself.", prereqs, children));

        controller.execute("Recursion");

        Topic saved = topics.getCurrentTopic();
        assertEquals("Recursion", saved.getName());
        assertEquals(4, saved.getNodes().size());
        assertEquals(1, topics.listTopics().size());

        assertEquals(saved.getRootNodeId(), topicVm.getState().selectedNodeId());
        assertEquals(saved.getRootNodeId(), topicVm.getState().topic().rootNodeId());
        assertNull(detailVm.getState().openedNode());
    }

    /** When the LLM fails, the launcher shows the error and nothing is saved. */
    @Test
    void serviceFailureShowsErrorOnLauncherAndSavesNothing() {
        llm.failWithLlmError();

        controller.execute("Recursion");

        assertEquals("Couldn't reach the AI service", startupVm.getState().nonFatalErrorMessage());
        assertEquals(List.of(), topics.listTopics());
        assertNull(topicVm.getState().topic());
    }

    /** A blank title shows an error on the launcher, without calling the LLM. */
    @Test
    void blankTitleShowsErrorOnLauncher() {
        controller.execute("  ");

        assertEquals("Title cannot be empty", startupVm.getState().nonFatalErrorMessage());
        assertEquals(List.of(), llm.calls());
    }

    /** Without an LLM provider the notice offers the settings screen and nothing is saved. */
    @Test
    void missingSettingsShowsNotice() {
        llm.failWithMissingSettings();

        controller.execute("Recursion");

        assertEquals(NoticeViewState.empty().withMissingSettings(), noticeVm.getState());
        assertEquals(List.of(), topics.listTopics());
    }
}
