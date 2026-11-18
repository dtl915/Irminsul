package use_case.open_node;

import use_case.share.LLMOutputBoundary;

public interface OpenNodeOutputBoundary extends LLMOutputBoundary {
    void prepareSuccessView(OpenNodeOutputData outputData);

    void prepareFailView(String message);
}
