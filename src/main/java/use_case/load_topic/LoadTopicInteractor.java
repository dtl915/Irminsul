package use_case.load_topic;

import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;
import use_case.share.TopicDto;

/**
 * Interactor of use case UC-13, "Load a Saved Topic (Resume)": loads the topic
 * from the repository and presents it, or presents a failure.
 */
public class LoadTopicInteractor implements LoadTopicInputBoundary {

    /** Where the results are sent. */
    private final LoadTopicOutputBoundary presenter;
    /** Where the topic is loaded from. */
    private final TopicRepository topicRepo;

    /**
     * Creates the interactor.
     *
     * @param presenter the output boundary that presents the result
     * @param topicRepo the repository the topic is loaded from
     */
    public LoadTopicInteractor(LoadTopicOutputBoundary presenter, TopicRepository topicRepo) {
        this.presenter = presenter;
        this.topicRepo = topicRepo;
    }

    /**
     * Loads the topic and presents it. Presents a failure if the repository cannot
     * load it.
     *
     * @param inputData the id of the topic to load
     */
    @Override
    public void execute(LoadTopicInputData inputData) {
        Topic topic;
        try {
            topic = topicRepo.loadTopic(inputData.topicId());
        } catch (RepositoryException e) {
            presenter.prepareFailView("This topic couldn't be opened");
            return;
        }

        presenter.prepareSuccessView(new LoadTopicOutputData(TopicDto.from(topic)));

    }
}
