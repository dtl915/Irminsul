package interface_adapter.load_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.gateway.TopicSummary;
import use_case.load_topic.LoadTopicOutputData;
import use_case.share.ConversationDto;
import use_case.share.TopicDto;

class LoadTopicPresenterTest {

    private StartupViewModel startupVm;
    private TopicViewModel topicVm;
    private NodeDetailViewModel nodeVm;
    private ConversationViewModel conversationVm;
    private LoadTopicPresenter presenter;

    @BeforeEach
    void setUp() {
        startupVm = new StartupViewModel();
        topicVm = new TopicViewModel();
        nodeVm = new NodeDetailViewModel();
        conversationVm = new ConversationViewModel();
        presenter = new LoadTopicPresenter(startupVm, topicVm, nodeVm, conversationVm);
    }

    @Test
    void successShowsTopicAndResetsOtherPanels() {
        TopicDto topic = new TopicDto("t", "r", List.of(), List.of());
        nodeVm.setState(NodeDetailViewState.empty().withError("old"));
        conversationVm.setState(new ConversationViewState(new ConversationDto("n", List.of()), "old"));
        startupVm.setState(startupVm.getState().withNonFatalErrorMessage("old"));

        presenter.prepareSuccessView(new LoadTopicOutputData(topic));

        assertEquals(topic, topicVm.getState().topic());
        assertEquals(NodeDetailViewState.empty(), nodeVm.getState());
        assertEquals(ConversationViewState.empty(), conversationVm.getState());
        assertNull(startupVm.getState().nonFatalErrorMessage());
    }

    @Test
    void failShowsNonFatalErrorAndKeepsTheRest() {
        List<TopicSummary> topics = List.of(new TopicSummary("1", "A", Instant.EPOCH));
        startupVm.setState(startupVm.getState().withTopics(topics));
        TopicDto open = new TopicDto("t", "r", List.of(), List.of());
        topicVm.setState(topicVm.getState().withTopic(open));

        presenter.prepareFailView("nope");

        assertEquals("nope", startupVm.getState().nonFatalErrorMessage());
        assertEquals(topics, startupVm.getState().topics());
        assertEquals(open, topicVm.getState().topic());
    }

    @Test
    void failKeepsStartupError() {
        startupVm.setState(startupVm.getState().withError("fatal"));

        presenter.prepareFailView("nope");

        assertEquals("fatal", startupVm.getState().errorMessage());
    }
}
