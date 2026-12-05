package use_case.delete_node;

import java.util.*;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;


public class DeleteNodeInteractor implements DeleteNodeInputBoundary {

    private final TopicRepository repository;
    private final DeleteNodeOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param repository the topic storage
     * @param presenter  told the outcome
     */
    public DeleteNodeInteractor(TopicRepository repository, DeleteNodeOutputBoundary presenter) {
        this.repository = repository;
        this.presenter = presenter;
    }

    @Override
    public void execute(DeleteNodeInputData inputData) {
        String nodeId = inputData.nodeId();

        Topic topic;
        try {
            topic = repository.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView("No topic is open");
            return;
        }

        if (!containsNode(topic, nodeId)) {
            presenter.prepareFailView("Concept not found");
            return;
        }

        if (nodeId.equals(topic.getRootNodeId())) {
            presenter.prepareFailView("The root concept can't be deleted");
            return;
        }


        List<ConceptNode> toRemove = topic.getDeleteNodeImpact(nodeId);

        if (!inputData.confirmed()) {
            presenter.prepareConfirmationView(nodeId, confirmationData(toRemove));   // CHECK signature
            return;
        }

        Set<String> ids = new HashSet<>();
        for (ConceptNode node : toRemove) {
            ids.add(node.getId());
        }

        try {
            repository.deleteNodes(ids);               // storage first: nodes, edges and their conversations
        } catch (RepositoryException e) {
            presenter.prepareFailView("can't delete the concept");
            return;                                    // the live topic hasn't been touched
        }
        topic.removeNode(nodeId);                      // then the live topic

        presenter.prepareSuccessView(new DeleteNodeOutputData(new ArrayList<>(ids)));
    }

    /** One entry per node the warning should list. */
    private static List<DeleteConfirmationData> confirmationData(List<ConceptNode> nodes) {
        List<DeleteConfirmationData> data = new ArrayList<>();
        for (ConceptNode node : nodes) {
            data.add(new DeleteConfirmationData(node.getId(), node.getTitle()));   // CHECK fields
        }
        return data;
    }

    /**
     * Tells whether the topic has a node with the given id.
     *
     * @param topic  the topic to look in
     * @param nodeId the id to look for
     * @return true if such a node exists
     */
    private static boolean containsNode(Topic topic, String nodeId) {
    for (ConceptNode node : topic.getNodes()) {
        if (node.getId().equals(nodeId)) {
            return true;
        }
    }
    return false;
    }

}
