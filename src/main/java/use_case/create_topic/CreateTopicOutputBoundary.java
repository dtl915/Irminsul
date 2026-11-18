package use_case.create_topic;

import use_case.share.LLMOutputBoundary;

public interface CreateTopicOutputBoundary extends LLMOutputBoundary {
    void prepareSuccessView(CreateTopicOutputData outputData);

    void prepareFailView(String message);
}
