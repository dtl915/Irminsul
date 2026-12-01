package interface_adapter.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.Topic;
import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.create_topic.CreateTopicInteractor;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.NodeDto;

/** Controller -> interactor -> presenter -> view models for UC-1, with an in-memory repository. */
class CreateTopicFlowTest {

    private InMemoryTopicRepository topics;
    private FakeLLMGateway llm;
    private TopicViewModel topicVm;
    private NodeDetailViewModel detailVm;
    private StartupViewModel startupVm;
    private ViewManagerModel viewManager;
    private CreateTopicController controller;

    /** Starts on the launcher with an empty repository. */
    @BeforeEach
    void setUp() {
        topics = new InMemoryTopicRepository(new InMemoryConversationRepository());
        llm = new FakeLLMGateway();
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();
        startupVm = new StartupViewModel();
        viewManager = new ViewManagerModel();

        CreateTopicPresenter presenter = new CreateTopicPresenter(topicVm, detailVm,
                new ConversationViewModel(), startupVm, viewManager);
        CreateTopicInteractor interactor = new CreateTopicInteractor(topics, llm,
                new ChildTitlesContextBuilder(), presenter);
        controller = new CreateTopicController(interactor);
    }

    /** The new topic is saved and opened, and the graph screen shows it with the root open. */
    @Test
    void newTopicIsSavedAndShown() {
        List<String> prereqs = List.of("Functions");
        List<String> children = List.of("Base case", "Call stack");
        llm.expansions.add(new ExpansionResult("Calls itself.", prereqs, children));

        controller.execute("Recursion");

        Topic saved = topics.getCurrentTopic();
        assertEquals("Recursion", saved.getName());
        assertEquals(4, saved.getNodes().size());
        assertEquals(1, topics.listTopics().size());

        assertEquals(ViewManagerModel.GRAPH, viewManager.getState());
        assertEquals(saved.getRootNodeId(), topicVm.getState().selectedNodeId());
        NodeDto openedRoot = detailVm.getState().openedNode();
        assertEquals("Recursion", openedRoot.title());
        assertEquals("Calls itself.", openedRoot.overview());
        assertEquals(2, detailVm.getState().openedChildren().size());
    }

    /** When the LLM fails, the launcher shows the error and nothing is saved. */
    @Test
    void serviceFailureStaysOnLauncherAndSavesNothing() {
        llm.failWithLlmError();

        controller.execute("Recursion");

        assertEquals(ViewManagerModel.LAUNCHER, viewManager.getState());
        assertEquals("Couldn't reach the AI service", startupVm.getState().nonFatalErrorMessage());
        assertEquals(List.of(), topics.listTopics());
        assertNull(topicVm.getState().topic());
    }

    /** A blank title stays on the launcher with an error, without calling the LLM. */
    @Test
    void blankTitleStaysOnLauncher() {
        controller.execute("  ");

        assertEquals(ViewManagerModel.LAUNCHER, viewManager.getState());
        assertEquals("Title cannot be empty", startupVm.getState().nonFatalErrorMessage());
        assertEquals(List.of(), llm.calls);
    }

    /** Without an LLM provider the settings screen opens and nothing is saved. */
    @Test
    void missingSettingsOpensSettings() {
        llm.failWithMissingSettings();

        controller.execute("Recursion");

        assertEquals(ViewManagerModel.SETTINGS, viewManager.getState());
        assertEquals(List.of(), topics.listTopics());
    }
}
