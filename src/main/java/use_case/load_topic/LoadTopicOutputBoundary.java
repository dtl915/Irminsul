package use_case.load_topic;

/**
 * Output boundary of use case UC-13, "Load a Saved Topic (Resume)", implemented
 * by the presenter.
 * The use case loads a saved topic and makes it the current topic.
 */
public interface LoadTopicOutputBoundary {

    /**
     * Presents the result when the topic was loaded.
     *
     * @param outputData the loaded topic with all its nodes and edges
     */
    void prepareSuccessView(LoadTopicOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
