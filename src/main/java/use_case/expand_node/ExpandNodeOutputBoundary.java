package use_case.expand_node;

import use_case.share.LLMOutputBoundary;

public interface ExpandNodeOutputBoundary extends LLMOutputBoundary {
    void prepareSuccessView(ExpandNodeOutputData outputData);

    void prepareFailView(String message);
}
