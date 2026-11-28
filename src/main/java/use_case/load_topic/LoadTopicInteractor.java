package use_case.load_topic;

import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;
import use_case.share.TopicDto;

public class LoadTopicInteractor implements LoadTopicInputBoundary {

    private final LoadTopicOutputBoundary presenter;
    private final TopicRepository topicRepo;

    public LoadTopicInteractor(LoadTopicOutputBoundary presenter, TopicRepository topicRepo) {
        this.presenter = presenter;
        this.topicRepo = topicRepo;
    }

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
