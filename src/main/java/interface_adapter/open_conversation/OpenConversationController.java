package interface_adapter.open_conversation;

import use_case.open_conversation.OpenConversationInputBoundary;
import use_case.open_conversation.OpenConversationInputData;

public class OpenConversationController {
    /** The use case this controller runs. */
    private final OpenConversationInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public OpenConversationController(OpenConversationInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks to open a concept's conversation.
     *
     * @param nodeId the id of the concept
     */
    public void execute(String nodeId) {
        interactor.execute(new OpenConversationInputData(nodeId));
    }
}
