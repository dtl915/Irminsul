package interface_adapter.create_topic;

import use_case.create_topic.CreateTopicOutputBoundary;
import use_case.create_topic.CreateTopicOutputData;

public class CreateTopicPresentor implements CreateTopicOutputBoundary {

    @Override
    public void prepareSuccessView(CreateTopicOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareMissingSettingsView() {
    }
}
