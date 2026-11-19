package interface_adapter.load_topic;

import use_case.load_topic.LoadTopicOutputBoundary;
import use_case.load_topic.LoadTopicOutputData;

public class LoadTopicPresenter implements LoadTopicOutputBoundary {

    @Override
    public void prepareSuccessView(LoadTopicOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
