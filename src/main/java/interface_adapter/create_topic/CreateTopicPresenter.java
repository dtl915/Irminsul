package interface_adapter.create_topic;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.startup.StartupViewModel;
import interface_adapter.view_model.startup.StartupViewState;
import use_case.create_topic.CreateTopicOutputBoundary;
import use_case.create_topic.CreateTopicOutputData;
import use_case.share.TopicDto;

/**
 * Presenter of use case UC-1: shows the new topic on the graph screen with
 * its root selected, or shows an error on the screen the user is
 * on; opens the settings screen if no provider is set.
 */
public class CreateTopicPresenter implements CreateTopicOutputBoundary {

    private final TopicViewModel topicVm;
    private final NodeDetailViewModel nodeDetailVm;
    private final ConversationViewModel conversationVm;
    private final StartupViewModel startupVm;
    private final ViewManagerModel viewManager;

    /**
     * Creates the presenter.
     *
     * @param topicVm        the view model of the graph, which shows the new topic
     * @param nodeDetailVm   the view model of the node panel, reset on success
     * @param conversationVm the view model of the conversation panel, reset on success
     * @param startupVm      the view model of the launcher, which shows errors
     *                       while the launcher is on screen
     * @param viewManager    switches between screens
     */
    public CreateTopicPresenter(TopicViewModel topicVm, NodeDetailViewModel nodeDetailVm,
            ConversationViewModel conversationVm, StartupViewModel startupVm, ViewManagerModel viewManager) {
        this.topicVm = topicVm;
        this.nodeDetailVm = nodeDetailVm;
        this.conversationVm = conversationVm;
        this.startupVm = startupVm;
        this.viewManager = viewManager;
    }

    /**
     * Shows the new topic: the graph with the root selected, and empty node
     * and conversation panels (a node opens there only through UC-3). Clears
     * the launcher's error and switches to the graph screen.
     *
     * @param outputData the new topic
     */
    @Override
    public void prepareSuccessView(CreateTopicOutputData outputData) {
        TopicDto topic = outputData.topic();
        showGraph(topic);
        nodeDetailVm.setState(NodeDetailViewState.empty());
        conversationVm.setState(ConversationViewState.empty());

        StartupViewState launcher = startupVm.getState();
        startupVm.setState(launcher.withLoadError(null));
        viewManager.setState(ViewManagerModel.GRAPH);
    }

    /**
     * Shows the error on the screen the user is on: the graph screen (a save
     * error after the topic was shown) or the launcher (a blank title or a
     * failed request, where nothing was created).
     *
     * @param message a user-readable description of what went wrong
     */
    @Override
    public void prepareFailView(String message) {
        boolean onGraph = ViewManagerModel.GRAPH.equals(viewManager.getState());
        if (onGraph) {
            TopicViewState graph = topicVm.getState();
            topicVm.setState(graph.withError(message));
            return;
        }
        StartupViewState launcher = startupVm.getState();
        startupVm.setState(launcher.withLoadError(message));
    }

    /** Opens the settings screen so the user can set up an LLM provider. */
    @Override
    public void prepareMissingSettingsView() {
        viewManager.setState(ViewManagerModel.SETTINGS);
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
