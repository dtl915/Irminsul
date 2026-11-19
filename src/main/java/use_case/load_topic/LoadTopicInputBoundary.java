package use_case.load_topic;

/**
 * Input boundary of use case UC-13, "Load a Saved Topic (Resume)", called by the controller.
 * The use case loads a saved topic and makes it the current topic.
 */
public interface LoadTopicInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the id of the topic to load
     */
    void execute(LoadTopicInputData inputData);
}
