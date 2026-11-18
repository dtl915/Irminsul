package use_case.open_conversation;

public interface OpenConversationOutputBoundary {
    void prepareSuccessView(OpenConversationOutputData outputData);

    void prepareFailView(String message);
}
