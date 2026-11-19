package use_case.create_topic;

import use_case.share.LLMOutputBoundary;

/**
 * Output boundary of use case UC-1, "Create a New Topic from a Root Concept", implemented by the presenter.
 * The use case creates a new topic with its root node and has the LLM expand that root.
 */
public interface CreateTopicOutputBoundary extends LLMOutputBoundary {

    /**
     * Presents the result when the topic was created.
     *
     * @param outputData the new topic with its root node
     */
    void prepareSuccessView(CreateTopicOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
