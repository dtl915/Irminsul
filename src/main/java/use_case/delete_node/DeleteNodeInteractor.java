package use_case.delete_node;

import java.util.*;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;


public class DeleteNodeInteractor implements DeleteNodeInputBoundary {

    private final TopicRepository repository;
    private final DeleteNodeOutputBoundary presenter;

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
        } catch (RepositoryException e) {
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



}
