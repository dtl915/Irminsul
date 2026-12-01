package interface_adapter.ask_question;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import use_case.ask_question.AskQuestionOutputBoundary;
import use_case.ask_question.AskQuestionOutputData;
import use_case.share.ConversationDto;

/**
 * Presenter of use case UC-10: adds the new question and answer to the open
 * conversation, or shows the error; opens the settings screen if no provider
 * is set. Keeping or clearing the text the user typed is up to the view: it
 * should clear it when the turn appears and keep it when an error appears.
 */
public class AskQuestionPresenter implements AskQuestionOutputBoundary {

    private final ConversationViewModel conversationVm;
    private final ViewManagerModel viewManager;

    /**
     * Creates the presenter.
     *
     * @param conversationVm the view model of the conversation panel
     * @param viewManager    switches between screens, used to open the settings screen
     */
    public AskQuestionPresenter(ConversationViewModel conversationVm, ViewManagerModel viewManager) {
        this.conversationVm = conversationVm;
        this.viewManager = viewManager;
    }

    /**
     * Appends the question and the answer to the conversation panel, if it
     * still shows the conversation of the node asked about. If the user has
     * opened another node's conversation in the meantime, the panel is left
     * alone; the new turn is saved and appears when that node is reopened.
     *
     * @param outputData the node's id, the question and the answer
     */
    @Override
    public void prepareSuccessView(AskQuestionOutputData outputData) {
        ConversationViewState state = conversationVm.getState();
        if (!showsConversationOf(state, outputData.nodeId())) {
            return;
        }
        ConversationViewState withTurn = state.withNewTurn(outputData.question(), outputData.answer());
        conversationVm.setState(withTurn);
    }

    /**
     * Shows the error in the conversation panel; the messages already shown stay.
     *
     * @param message a user-readable description of what went wrong
     */
    @Override
    public void prepareFailView(String message) {
        ConversationViewState state = conversationVm.getState();
        conversationVm.setState(state.withError(message));
    }

    /** Opens the settings screen so the user can set up an LLM provider. */
    @Override
    public void prepareMissingSettingsView() {
        viewManager.setState(ViewManagerModel.SETTINGS);
    }

    /**
     * Tells whether the panel shows the conversation of a given node.
     *
     * @param state  the panel's state
     * @param nodeId the id of the node
     * @return true if that node's conversation is open
     */
    private static boolean showsConversationOf(ConversationViewState state, String nodeId) {
        ConversationDto conversation = state.conversation();
        return conversation != null && conversation.nodeId().equals(nodeId);
    }
}
