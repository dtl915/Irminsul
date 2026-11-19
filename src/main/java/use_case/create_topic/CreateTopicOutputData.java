package use_case.create_topic;

import use_case.share.TopicDto;

/**
 * Output of use case UC-1, "Create a New Topic from a Root Concept": the result of the created topic.
 *
 * @param topic the new topic
 */
public record CreateTopicOutputData(TopicDto topic) {

}
