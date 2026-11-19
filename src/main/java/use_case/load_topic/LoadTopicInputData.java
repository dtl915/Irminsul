package use_case.load_topic;

/**
 * Input of use case UC-13, "Load a Saved Topic (Resume)": what is needed when it loads a topic.
 *
 * @param topicId the id of the topic to load
 */
public record LoadTopicInputData(String topicId) {

}
