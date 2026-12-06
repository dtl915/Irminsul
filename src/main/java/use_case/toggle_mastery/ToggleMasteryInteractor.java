package use_case.toggle_mastery;

import entity.ConceptNode;
import entity.Topic;
import entity.ConceptNode.States;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;

/**
 * Interactor of use case UC-8, "Toggle Mastery of a Concept Node": marks a node
 * as mastered,
 * or as visited if it already was mastered, and saves the topic. If the save
 * fails, the
 * node's previous state is restored.
 */
public class ToggleMasteryInteractor implements ToggleMasteryInputBoundary {

    /** Where the topic is read from and saved to. */
    private final TopicRepository topicRepo;
    /** Where the results are sent. */
    private final ToggleMasteryOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param topicRepo the gateway to the current topic's storage
     * @param presenter the output boundary that presents the result
     */
    public ToggleMasteryInteractor(TopicRepository topicRepo, ToggleMasteryOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.presenter = presenter;
    }

    /**
     * Toggles the node's mastery and reports the result to the presenter. Reports a
     * failure
     * if the node doesn't exist or the topic can't be saved.
     *
     * @param inputData the node whose mastery to toggle
     */
    @Override
    public void execute(ToggleMasteryInputData inputData) {

        Topic topic;

        try {
            topic = topicRepo.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView("no topic is loaded");
            return;
        }
        ConceptNode node;
        try {
            node = topic.getNode(inputData.nodeId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("Concept not found");
            return;
        }

        States oldState = node.getState();
        if (oldState == States.MASTERED) {
            node.markVisited();
        } else {
            node.markMastered();
        }
        try {
            topicRepo.save(topic);
        } catch (RepositoryException e) {
            node.setState(oldState);
            presenter.prepareFailView("Couldn't set the state");
            return;
        }

        presenter.prepareSuccessView(new ToggleMasteryOutputData(node.getId(), node.getState().name()));
    }
}
