package interface_adapter.open_conversation;

import use_case.open_conversation.OpenConversationInputBoundary;
import use_case.open_conversation.OpenConversationInputData;

public class OpenConversationController {
    private final OpenConversationInputBoundary interactor;

    public OpenConversationController(OpenConversationInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String nodeId) {
        interactor.execute(new OpenConversationInputData(nodeId));
    }
}
