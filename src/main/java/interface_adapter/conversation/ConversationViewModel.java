package interface_adapter.conversation;

import interface_adapter.ViewModel;

public class ConversationViewModel extends ViewModel<ConversationViewState> {

    public ConversationViewModel() {
        super("conversation", ConversationViewState.empty());
    }

}
