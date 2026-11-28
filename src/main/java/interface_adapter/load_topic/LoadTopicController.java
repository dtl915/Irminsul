package interface_adapter.load_topic;

import use_case.load_topic.LoadTopicInputBoundary;
import use_case.load_topic.LoadTopicInputData;

public class LoadTopicController {
    private final LoadTopicInputBoundary interactor;

    public LoadTopicController(LoadTopicInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String topicId) {
        interactor.execute(new LoadTopicInputData(topicId));
    }
}
