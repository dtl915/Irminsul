package interface_adapter.create_topic;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import interface_adapter.view_model.startup.StartupViewModel;
import interface_adapter.view_model.startup.StartupViewState;
import use_case.create_topic.CreateTopicOutputBoundary;
import use_case.create_topic.CreateTopicOutputData;
import use_case.gateway.TopicSummary;
import use_case.share.TopicDto;

/**
 * Presenter of use case UC-1: puts the new topic in the graph's view model
 * with its root selected, or the error in the launcher's view model; reports
 * a missing LLM provider through the notice. It never switches screens: the
 * view decides which screen to show.
 */
public class CreateTopicPresenter implements CreateTopicOutputBoundary {

    /** The topic graph's view model. */
    private final TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeDetailVm;
    /** The conversation panel's view model. */
    private final ConversationViewModel conversationVm;
    /** The startup screen's view model. */
    private final StartupViewModel startupVm;
    /** The notice banner's view model. */
    private final NoticeViewModel noticeVm;

    /**
     * Creates the presenter.
     *
     * @param topicVm        the view model of the graph, which shows the new topic
     * @param nodeDetailVm   the view model of the node panel, reset on success
     * @param conversationVm the view model of the conversation panel, reset on success
     * @param startupVm      the view model of the launcher, which shows errors
     * @param noticeVm       the shared view model of the notice, which reports a
     *                       missing LLM provider
     */
    public CreateTopicPresenter(TopicViewModel topicVm, NodeDetailViewModel nodeDetailVm,
            ConversationViewModel conversationVm, StartupViewModel startupVm, NoticeViewModel noticeVm) {
        this.topicVm = topicVm;
        this.nodeDetailVm = nodeDetailVm;
        this.conversationVm = conversationVm;
        this.startupVm = startupVm;
        this.noticeVm = noticeVm;
    }

    /**
     * Shows the new topic. First empties the node and conversation panels (a
     * node opens there only through UC-3), clears the launcher's error and
     * puts the new topic at the top of the saved-topics list, then sets the
     * graph to the new topic with the root selected. The graph
     * is set last because listeners are told at once, and the panels must
     * already be reset when they hear of the new topic.
     *
     * @param outputData the new topic
     */
    @Override
    public void prepareSuccessView(CreateTopicOutputData outputData) {
        nodeDetailVm.setState(NodeDetailViewState.empty());
        conversationVm.setState(ConversationViewState.empty());
        TopicDto topic = outputData.topic();
        StartupViewState launcher = startupVm.getState();
        List<TopicSummary> topics = new ArrayList<>();
        topics.add(new TopicSummary(topic.topicId(), topic.findNode(topic.rootNodeId()).title(), Instant.now()));
        launcher.topics().stream()
                .filter(summary -> !summary.id().equals(topic.topicId()))
                .forEach(topics::add);
        startupVm.setState(launcher.withNonFatalErrorMessage(null).withTopics(topics));

        showGraph(topic);
    }

    /**
     * Shows the error on the launcher. Every UC-1 failure happens before the
     * topic is shown, so the graph is left alone.
     *
     * @param message a user-readable description of what went wrong
     */
    @Override
    public void prepareFailView(String message) {
        StartupViewState launcher = startupVm.getState();
        startupVm.setState(launcher.withNonFatalErrorMessage(message));
    }

    /** Tells the user through the notice that no LLM provider is set, offering the settings screen. */
    @Override
    public void prepareMissingSettingsView() {
        NoticeViewState notice = noticeVm.getState();
        noticeVm.setState(notice.withMissingSettings());
    }

    /**
     * Replaces the graph with the new topic and selects its root.
     *
     * @param topic the new topic
     */
    private void showGraph(TopicDto topic) {
        TopicViewState withTopic = topicVm.getState().withTopic(topic);
        TopicViewState rootSelected = withTopic.withSelection(topic.rootNodeId());
        topicVm.setState(rootSelected);
    }
}
