package interface_adapter.load_topic;

import use_case.load_topic.LoadTopicInputBoundary;
import use_case.load_topic.LoadTopicInputData;

/**
 * Controller of use case UC-13, "Load a Saved Topic (Resume)": passes the id of
 * the chosen topic to the use case.
 */
public class LoadTopicController {
    /** The use case this controller runs. */
    private final LoadTopicInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the input boundary of the use case
     */
    public LoadTopicController(LoadTopicInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks the use case to load a topic.
     *
     * @param topicId the id of the topic to load
     */
    public void execute(String topicId) {
        interactor.execute(new LoadTopicInputData(topicId));
    }
}
