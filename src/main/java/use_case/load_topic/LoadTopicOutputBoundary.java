package use_case.load_topic;

public interface LoadTopicOutputBoundary {
    void prepareSuccessView(LoadTopicOutputData outputData);

    void prepareFailView(String message);
}
