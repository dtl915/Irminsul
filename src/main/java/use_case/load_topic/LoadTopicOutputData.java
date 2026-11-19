package use_case.load_topic;

import use_case.share.TopicDto;

/**
 * Output of use case UC-13, "Load a Saved Topic (Resume)": the result of the loaded topic.
 *
 * @param topic the loaded topic
 */
public record LoadTopicOutputData(TopicDto topic) {

}
