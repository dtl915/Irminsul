package interface_adapter.open_conversation;

import use_case.open_conversation.OpenConversationOutputBoundary;
import use_case.open_conversation.OpenConversationOutputData;

public class OpenConversationPresenter implements OpenConversationOutputBoundary {

    @Override
    public void prepareSuccessView(OpenConversationOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
