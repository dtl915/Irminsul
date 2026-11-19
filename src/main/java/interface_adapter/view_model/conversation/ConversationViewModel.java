package interface_adapter.view_model.conversation;

import interface_adapter.view_model.ViewModel;

public class ConversationViewModel extends ViewModel<ConversationViewState> {

    public ConversationViewModel() {
        super("conversation", ConversationViewState.empty());
    }

}
