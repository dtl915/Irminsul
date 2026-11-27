package use_case.open_node;

import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;
import use_case.share.NodeDto;

/**
 * Interactor of use case UC-3, "Open an Expanded Concept Node (View &amp; Mark Visited)".
 * Shows an expanded node with its neighbours, marking it visited the first time.
 */
public class OpenNodeInteractor implements OpenNodeInputBoundary {

    private final TopicRepository topicRepo;
    private final OpenNodeOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param topicRepo the repository holding the current topic
     * @param presenter the output boundary to report to
     */
    public OpenNodeInteractor(TopicRepository topicRepo, OpenNodeOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.presenter = presenter;
    }

    @Override
    public void execute(OpenNodeInputData inputData) {
        Topic topic = topicRepo.getCurrentTopic();
        ConceptNode node;
        try {
            node = topic.getNode(inputData.nodeId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("This concept no longer exists");
            return;
        }
        if (!node.isExpanded()) {
            presenter.prepareFailView("This concept has not been expanded yet");
            return;
        }

        if (node.getState() == ConceptNode.States.UNVISITED) {
            node.markVisited();
            try {
                topicRepo.save(topic);
            } catch (RepositoryException e) {
                presenter.prepareFailView("Couldn't save the topic");
                return;
            }
        }

        List<NodeDto> prereqs = topic.getPrereqs(node.getId()).stream().map(NodeDto::from).toList();
        List<NodeDto> children = topic.getChildren(node.getId()).stream().map(NodeDto::from).toList();
        presenter.prepareSuccessView(new OpenNodeOutputData(NodeDto.from(node), prereqs, children));
    }
}
