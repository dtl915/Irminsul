package use_case.create_topic;

/**
 * Input boundary of use case UC-1, "Create a New Topic from a Root Concept", called by the controller.
 * The use case creates a new topic with its root node and has the LLM expand that root.
 */
public interface CreateTopicInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the title of the new topic
     */
    void execute(CreateTopicInputData inputData);
}
