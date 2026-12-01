package use_case.toggle_mastery;

import entity.ConceptNode;
import entity.Topic;
import entity.ConceptNode.States;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;

public class ToggleMasteryInteractor implements ToggleMasteryInputBoundary {

    private final TopicRepository topicRepo;
    private final ToggleMasteryOutputBoundary presenter;

    public ToggleMasteryInteractor(TopicRepository topicRepo, ToggleMasteryOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.presenter = presenter;
    }

    @Override
    public void execute(ToggleMasteryInputData inputData) {
        Topic topic = topicRepo.getCurrentTopic();
        ConceptNode node;
        try {
            node = topic.getNode(inputData.nodeId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("Concept not found");
            return;
        }

        States oldState = node.getState();
        node.markMastered();

        try {
            topicRepo.save(topic);
        } catch (RepositoryException e) {
            node.setState(oldState);
            presenter.prepareFailView("Couldn't set the state");
            return;
        }

        presenter.prepareSuccessView(new ToggleMasteryOutputData(node.getId(), States.MASTERED.name()));

    }
}
