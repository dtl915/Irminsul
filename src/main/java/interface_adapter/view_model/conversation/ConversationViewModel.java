package interface_adapter.view_model.conversation;

import interface_adapter.view_model.ViewModel;

/** The conversation panel's view model. */
public class ConversationViewModel extends ViewModel<ConversationViewState> {

    /** Creates the view model with an empty state. */
    public ConversationViewModel() {
        super("conversation", ConversationViewState.empty());
    }

}
