package interface_adapter.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.create_topic.CreateTopicOutputData;
import use_case.gateway.TopicSummary;
import use_case.share.ConversationDto;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests for {@link CreateTopicPresenter}: what the screens show after UC-1. */
class CreateTopicPresenterTest {

    /** The new topic's root. */
    private static final NodeDto ROOT = new NodeDto("r", "Groups", "overview", "VISITED", true);
    /** The root's prerequisite. */
    private static final NodeDto PREREQ = new NodeDto("p", "Sets", "", "UNVISITED", false);
    /** The root's first child. */
    private static final NodeDto CHILD1 = new NodeDto("c1", "Subgroups", "", "UNVISITED", false);
    /** The root's second child. */
    private static final NodeDto CHILD2 = new NodeDto("c2", "Cosets", "", "UNVISITED", false);
    /** The new topic. */
    private static final TopicDto TOPIC = new TopicDto("t", "r", List.of(ROOT, PREREQ, CHILD1, CHILD2),
            List.of(new EdgeDto("p", "r"), new EdgeDto("r", "c1"), new EdgeDto("r", "c2")));

    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** The conversation panel's view model. */
    private ConversationViewModel conversationVm;
    /** The startup screen's view model. */
    private StartupViewModel startupVm;
    /** The notice banner's view model. */
    private NoticeViewModel noticeVm;
    /** The presenter under test. */
    private CreateTopicPresenter presenter;

    /** Starts with every view model empty. */
    @BeforeEach
    void setUp() {
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();
        conversationVm = new ConversationViewModel();
        startupVm = new StartupViewModel();
        noticeVm = new NoticeViewModel();
        presenter = new CreateTopicPresenter(topicVm, detailVm, conversationVm, startupVm, noticeVm);
    }

    /** On success the graph shows the new topic with the root selected. */
    @Test
    void successShowsTopicWithRootSelected() {
        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(TOPIC, topicVm.getState().topic());
        assertEquals("r", topicVm.getState().selectedNodeId());
        assertNull(topicVm.getState().errorMessage());
    }

    /** On success the new topic goes to the top of the saved-topics list, before the older ones. */
    @Test
    void successListsTheNewTopicFirst() {
        TopicSummary older = new TopicSummary("old", "Rings", Instant.EPOCH);
        startupVm.setState(startupVm.getState().withTopics(List.of(older)));

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        List<TopicSummary> topics = startupVm.getState().topics();
        assertEquals(2, topics.size());
        assertEquals("t", topics.get(0).id());
        assertEquals("Groups", topics.get(0).name());
        assertEquals(older, topics.get(1));
    }

    /** On success a node left open from an earlier topic is closed; the root is not opened. */
    @Test
    void successClosesNodeOfEarlierTopic() {
        NodeDto oldNode = new NodeDto("old", "Old", "", "VISITED", true);
        detailVm.setState(new NodeDetailViewState(oldNode, List.of(), List.of(), null));

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(NodeDetailViewState.empty(), detailVm.getState());
    }

    /** On success a conversation left from an earlier topic is cleared. */
    @Test
    void successClearsConversationOfEarlierTopic() {
        ConversationDto old = new ConversationDto("old", List.of());
        conversationVm.setState(ConversationViewState.empty().withConversation(old));

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(ConversationViewState.empty(), conversationVm.getState());
    }

    /** On success the panels and the launcher error are reset before the graph hears of the new topic. */
    @Test
    void successResetsPanelsBeforeShowingTopic() {
        detailVm.setState(new NodeDetailViewState(ROOT, List.of(), List.of(), null));
        conversationVm.setState(ConversationViewState.empty().withConversation(new ConversationDto("r", List.of())));
        presenter.prepareFailView("Title cannot be empty");
        List<Object> seenWhenTopicSet = new ArrayList<>();
        topicVm.addPropertyChangeListener(e -> {
            seenWhenTopicSet.add(detailVm.getState());
            seenWhenTopicSet.add(conversationVm.getState());
            seenWhenTopicSet.add(startupVm.getState().nonFatalErrorMessage());
        });

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertEquals(Arrays.asList(NodeDetailViewState.empty(), ConversationViewState.empty(), null),
                seenWhenTopicSet);
    }

    /** On success an earlier launcher error is cleared. */
    @Test
    void successClearsLauncherError() {
        presenter.prepareFailView("Title cannot be empty");

        presenter.prepareSuccessView(new CreateTopicOutputData(TOPIC));

        assertNull(startupVm.getState().nonFatalErrorMessage());
    }

    /** A failure shows the error on the launcher and leaves the graph alone. */
    @Test
    void failShowsErrorOnLauncher() {
        presenter.prepareFailView("Couldn't reach the AI service");

        assertEquals("Couldn't reach the AI service", startupVm.getState().nonFatalErrorMessage());
        assertNull(topicVm.getState().topic());
        assertNull(topicVm.getState().errorMessage());
    }

    /** A failed save shows its error on the launcher; no topic reaches the graph (UC-12). */
    @Test
    void saveFailureShowsErrorOnLauncher() {
        presenter.prepareFailView("Couldn't save your changes");

        assertEquals("Couldn't save your changes", startupVm.getState().nonFatalErrorMessage());
        assertNull(topicVm.getState().topic());
        assertNull(topicVm.getState().errorMessage());
    }

    /** Without an LLM provider the notice says so and offers the settings screen. */
    @Test
    void missingSettingsShowsNoticeOfferingSettings() {
        presenter.prepareMissingSettingsView();

        assertEquals(NoticeViewState.empty().withMissingSettings(), noticeVm.getState());
        assertTrue(noticeVm.getState().offerSettings());
    }
}
