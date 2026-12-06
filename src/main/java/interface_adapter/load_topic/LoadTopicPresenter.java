package interface_adapter.load_topic;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.startup.StartupViewModel;

import use_case.load_topic.LoadTopicOutputBoundary;
import use_case.load_topic.LoadTopicOutputData;

/**
 * Presenter of use case UC-13, "Load a Saved Topic (Resume)": shows the loaded
 * topic and resets the node and conversation panels, or shows the load error on
 * the startup screen.
 */
public final class LoadTopicPresenter implements LoadTopicOutputBoundary {

    /** The startup screen's view model. */
    private final StartupViewModel startupVm;
    /** The topic graph's view model. */
    private final TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private final NodeDetailViewModel nodeVm;
    /** The conversation panel's view model. */
    private final ConversationViewModel conversationVm;

    /**
     * Creates the presenter.
     *
     * @param startupVm      the startup screen view model, which shows load errors
     * @param topicVm        the graph view model, which shows the loaded topic
     * @param nodeVm         the node detail view model, reset on success
     * @param conversationVm the conversation view model, reset on success
     */
    public LoadTopicPresenter(StartupViewModel startupVm, TopicViewModel topicVm, NodeDetailViewModel nodeVm,
            ConversationViewModel conversationVm) {
        this.startupVm = startupVm;
        this.topicVm = topicVm;
        this.nodeVm = nodeVm;
        this.conversationVm = conversationVm;
    }

    @Override
    public void prepareSuccessView(LoadTopicOutputData outputData) {
        nodeVm.setState(NodeDetailViewState.empty());
        conversationVm.setState(ConversationViewState.empty());
        startupVm.setState(startupVm.getState().withNonFatalErrorMessage(null));
        topicVm.setState(topicVm.getState().withTopic(outputData.topic()));
    }

    @Override
    public void prepareFailView(String message) {
        startupVm.setState(startupVm.getState().withNonFatalErrorMessage(message));
    }
}
