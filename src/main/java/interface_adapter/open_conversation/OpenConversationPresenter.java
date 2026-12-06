package interface_adapter.open_conversation;

import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.conversation.ConversationViewState;
import use_case.open_conversation.OpenConversationOutputBoundary;
import use_case.open_conversation.OpenConversationOutputData;
import use_case.share.ConversationDto;

public final class OpenConversationPresenter implements OpenConversationOutputBoundary {

    /** The conversation panel's view model. */
    private final ConversationViewModel vm;

    /**
     * Creates the presenter.
     *
     * @param vm the conversation's view model
     */
    public OpenConversationPresenter(ConversationViewModel vm) {
        this.vm = vm;
    }

    @Override
    public void prepareSuccessView(OpenConversationOutputData outputData) {
        ConversationDto conversation = outputData.conversation();
        vm.setState(vm.getState().withConversation(conversation));
    }

    @Override
    public void prepareFailView(String message) {
        vm.setState(ConversationViewState.empty().withError(message));
    }
}
