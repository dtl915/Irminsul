package use_case.open_node;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;
import use_case.share.NodeDto;

/**
 * Interactor of use case UC-3, "Open an Expanded Concept Node (View &amp; Mark Visited)".
 * Shows an expanded node with its neighbours, marking it visited the first time.
 * The node being expanded is a precondition: the view sends unexpanded nodes to
 * UC-2 instead (spec: UC-3 has no extensions).
 */
public class OpenNodeInteractor implements OpenNodeInputBoundary {

    private final TopicRepository topicRepo;
    private final OpenNodeOutputBoundary presenter;

    /**
     * Nodes marked visited in memory whose save failed. Opening one of them
     * again retries the save, so the visit is not lost (UC-12 3a keeps the
     * in-memory graph intact on a write failure).
     *
     * <p>TODO: once ConceptNode can undo markVisited (to be added by Claire),
     * restore the node's previous state on a failed save and remove this set.
     */
    private final Set<String> unsavedVisits = new HashSet<>();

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
        Topic topic;
        try {
            topic = topicRepo.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView("No topic is open");
            return;
        }
        ConceptNode node;
        try {
            node = topic.getNode(inputData.nodeId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("Concept not found");
            return;
        }

        boolean newlyVisited = node.getState() == ConceptNode.States.UNVISITED;
        if (newlyVisited || unsavedVisits.contains(node.getId())) {
            if (newlyVisited) {
                node.markVisited();
            }
            try {
                topicRepo.save(topic);
                unsavedVisits.remove(node.getId());
            } catch (RepositoryException e) {
                unsavedVisits.add(node.getId());
                presenter.prepareFailView("Couldn't save your changes");
                return;
            }
        }

        List<NodeDto> prereqs = topic.getPrereqs(node.getId()).stream().map(NodeDto::from).toList();
        List<NodeDto> children = topic.getChildren(node.getId()).stream().map(NodeDto::from).toList();
        presenter.prepareSuccessView(new OpenNodeOutputData(NodeDto.from(node), prereqs, children));
    }
}
