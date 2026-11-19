package use_case.create_topic;

/**
 * Input of use case UC-1, "Create a New Topic from a Root Concept": what is needed when it creates a topic.
 *
 * @param title the title of the new topic
 */
public record CreateTopicInputData(String title) {
}
