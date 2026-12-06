package use_case.open_node;

import java.util.ArrayList;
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

    /** Where the topic is read from and saved to. */
    private final TopicRepository topicRepo;
    /** Where the results are sent. */
    private final OpenNodeOutputBoundary presenter;

    /**
     * Nodes marked visited in memory whose save failed. A failed save does not
     * undo the visit (UC-12 3a keeps the in-memory graph intact); opening one
     * of these nodes again retries the save, so the visit is not lost.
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

    /**
     * Opens a node of the current topic. An unvisited node is marked visited
     * and the topic is saved; then the node is presented with its
     * prerequisites and children. Fails if no topic is open or the node does
     * not exist.
     *
     * <p>If the save fails, the node stays visited in memory and is still
     * opened, and then a save error is shown on top (UC-12 3a: alert the user
     * and keep the in-memory graph intact).
     *
     * @param inputData the id of the node to open
     */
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

        boolean saved = saveVisitIfNeeded(topic, node);

        String nodeId = node.getId();
        List<NodeDto> prereqs = toDtos(topic.getPrereqs(nodeId));
        List<NodeDto> children = toDtos(topic.getChildren(nodeId));
        NodeDto nodeDto = NodeDto.from(node);
        presenter.prepareSuccessView(new OpenNodeOutputData(nodeDto, prereqs, children));

        if (!saved) {
            presenter.prepareFailView("Couldn't save your changes");
        }
    }

    /**
     * Marks the node visited if it is unvisited, and saves the topic when the
     * node is newly visited or its earlier visit was never saved.
     *
     * @param topic the current topic
     * @param node  the node being opened
     * @return false if the save failed, true otherwise
     */
    private boolean saveVisitIfNeeded(Topic topic, ConceptNode node) {
        String nodeId = node.getId();
        boolean newlyVisited = node.getState() == ConceptNode.States.UNVISITED;
        boolean retryingSave = unsavedVisits.contains(nodeId);
        if (!newlyVisited && !retryingSave) {
            return true;
        }

        if (newlyVisited) {
            node.markVisited();
        }
        try {
            topicRepo.save(topic);
        } catch (RepositoryException e) {
            unsavedVisits.add(nodeId);
            return false;
        }
        unsavedVisits.remove(nodeId);
        return true;
    }

    /**
     * Copies nodes for the outer layers.
     *
     * @param nodes the nodes to copy
     * @return their DTOs, in the same order
     */
    private static List<NodeDto> toDtos(List<ConceptNode> nodes) {
        List<NodeDto> dtos = new ArrayList<>();
        for (ConceptNode node : nodes) {
            dtos.add(NodeDto.from(node));
        }
        return List.copyOf(dtos);
    }
}
