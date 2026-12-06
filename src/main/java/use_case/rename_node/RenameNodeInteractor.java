package use_case.rename_node;

import use_case.gateway.TopicRepository;
import entity.Topic;
import entity.ConceptNode;
import use_case.exceptions.RepositoryException;
import use_case.share.NodeDto;

public final class RenameNodeInteractor implements RenameNodeInputBoundary {

    /** Where the topic is loaded from and saved to. */
    private final TopicRepository repository;
    /** Where the results are sent. */
    private final RenameNodeOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param repository the topic storage
     * @param presenter  told the outcome
     */
    public RenameNodeInteractor(TopicRepository repository, RenameNodeOutputBoundary presenter) {
        this.repository = repository;
        this.presenter = presenter;
    }

    @Override
    public void execute(RenameNodeInputData inputData) {
        String nodeId = inputData.nodeId();
        String newTitle = inputData.newTitle();

        if (newTitle == null || newTitle.isBlank()) {
            presenter.prepareFailView("Title can't be empty.");
            return;
        }

        Topic topic;
        try {
            topic = repository.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView("No topic is open.");
            return;
        }

        ConceptNode node;
        try {
            node = topic.getNode(nodeId);
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("Concept not found.");
            return;
        }

        node = topic.getNode(nodeId);
        String oldTitle = node.getTitle();
        node.setTitle(newTitle);

        try {
            repository.save(topic);
        } catch (RepositoryException e) {
            node.setTitle(oldTitle);
            presenter.prepareFailView("Failed to save the new title.");
            return;
        }

        presenter.prepareSuccessView(new RenameNodeOutputData(NodeDto.from(node)));

    }

}
