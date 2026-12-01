package interface_adapter.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.create_topic.CreateTopicOutputData;
import use_case.share.ConversationDto;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link CreateTopicPresenter}: what the screens show after UC-1. */
class CreateTopicPresenterTest {

    private static final NodeDto ROOT = new NodeDto("r", "Groups", "overview", "VISITED", true);
    private static final NodeDto PREREQ = new NodeDto("p", "Sets", "", "UNVISITED", false);
    private static final NodeDto CHILD1 = new NodeDto("c1", "Subgroups", "", "UNVISITED", false);
    private static final NodeDto CHILD2 = new NodeDto("c2", "Cosets", "", "UNVISITED", false);
    private static final TopicDto TOPIC = new TopicDto("r", List.of(ROOT, PREREQ, CHILD1, CHILD2),
            List.of(new EdgeDto("p", "r"), new EdgeDto("r", "c1"), new EdgeDto("r", "c2")));

    private TopicViewModel topicVm;
    private NodeDetailViewModel detailVm;
    private ConversationViewModel conversationVm;
    private StartupViewModel startupVm;
    private ViewManagerModel viewManager;
    private CreateTopicPresenter presenter;

    /** Starts on the launcher, with every panel empty. */
    @BeforeEach
    void setUp() {
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();
        conversationVm = new ConversationViewModel();
        startupVm = new StartupViewModel();
        viewManager = new ViewManagerModel();
        presenter = new CreateTopicPresenter(topicVm, detailVm, conversationVm, startupVm, viewManager);
    }

    /** On success the graph shows the new topic with the root selected, and the graph screen is shown. */
    @Test
    void successShowsTopicWithRootSelectedOnGraphScreen() {
        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(TOPIC, topicVm.getState().topic());
        assertEquals("r", topicVm.getState().selectedNodeId());
        assertNull(topicVm.getState().errorMessage());
        assertEquals(ViewManagerModel.GRAPH, viewManager.getState());
    }

    /** On success the root opens in the node panel with its prerequisites and children. */
    @Test
    void successOpensRootWithItsNeighbours() {
        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(ROOT, detailVm.getState().openedNode());
        assertEquals(List.of(PREREQ), detailVm.getState().openedPrereqs());
        assertEquals(List.of(CHILD1, CHILD2), detailVm.getState().openedChildren());
    }

    /** A root with no neighbours (4b) opens with empty lists. */
    @Test
    void successWithOnlyARootOpensItAlone() {
        TopicDto onlyRoot = new TopicDto("r", List.of(ROOT), List.of());

        presenter.prepareSuccessView(new CreateTopicOutputData(onlyRoot));

        assertEquals(ROOT, detailVm.getState().openedNode());
        assertEquals(List.of(), detailVm.getState().openedPrereqs());
        assertEquals(List.of(), detailVm.getState().openedChildren());
    }

    /** On success a conversation left from an earlier topic is cleared. */
    @Test
    void successClearsConversationOfEarlierTopic() {
        ConversationDto old = new ConversationDto("old", List.of());
        conversationVm.setState(ConversationViewState.empty().withConversation(old));

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(ConversationViewState.empty(), conversationVm.getState());
    }

    /** On success an earlier launcher error is cleared. */
    @Test
    void successClearsLauncherError() {
        presenter.prepareFailView("Title cannot be empty");

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertNull(startupVm.getState().nonFatalErrorMessage());
    }

    /** A failure while on the launcher shows the error there and stays on the launcher. */
    @Test
    void failOnLauncherShowsErrorOnLauncher() {
        presenter.prepareFailView("Couldn't reach the AI service");

        assertEquals("Couldn't reach the AI service", startupVm.getState().nonFatalErrorMessage());
        assertNull(topicVm.getState().errorMessage());
        assertEquals(ViewManagerModel.LAUNCHER, viewManager.getState());
    }

    /** A save failure after the topic was shown appears on the graph screen, which keeps the topic. */
    @Test
    void failAfterSuccessShowsErrorOnGraph() {
        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        presenter.prepareFailView("Couldn't save your changes");

        assertEquals("Couldn't save your changes", topicVm.getState().errorMessage());
        assertEquals(TOPIC, topicVm.getState().topic());
        assertNull(startupVm.getState().nonFatalErrorMessage());
        assertEquals(ViewManagerModel.GRAPH, viewManager.getState());
    }

    /** Without an LLM provider the settings screen is opened. */
    @Test
    void missingSettingsOpensSettingsScreen() {
        presenter.prepareMissingSettingsView();

        assertEquals(ViewManagerModel.SETTINGS, viewManager.getState());
    }
}
