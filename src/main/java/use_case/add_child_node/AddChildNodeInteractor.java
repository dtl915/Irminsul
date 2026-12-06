package use_case.add_child_node;

import use_case.gateway.TopicRepository;
import entity.Topic;
import entity.ConceptNode;
import entity.Edge;
import use_case.exceptions.RepositoryException;
import use_case.share.NodeDto;
import use_case.share.EdgeDto;

public final class AddChildNodeInteractor implements AddChildNodeInputBoundary {

    /** Where the topic is loaded from and saved to. */
    private final TopicRepository repository;
    /** Where the results are sent. */
    private final AddChildNodeOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param repository the topic storage
     * @param presenter  told the outcome
     */
    public AddChildNodeInteractor(TopicRepository repository, AddChildNodeOutputBoundary presenter) {
        this.repository = repository;
        this.presenter = presenter;
    }

    @Override
    public void execute(AddChildNodeInputData inputData) {
        String parentId = inputData.parentId();
        String title = inputData.childTitle();

        if (title == null || title.isBlank()) {
            presenter.prepareFailView("Title can't be empty");
            return;
        }

        Topic topic;
        try {
            topic = repository.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView("No topic is open");
            return;
        }

        try {
            topic.getNode(parentId);
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("Concept not found");
            return;
        }

        ConceptNode childNode = new ConceptNode(title);
        topic.addChild(parentId, childNode);

        try {
            repository.save(topic);
        } catch (RepositoryException e) {
            topic.removeNode(childNode.getId());
            presenter.prepareFailView("Failed to save the new node");
            return;
        }

        AddChildNodeOutputData output = new AddChildNodeOutputData(
            NodeDto.from(childNode), EdgeDto.from(new Edge(parentId, childNode.getId())));
        presenter.prepareSuccessView(output);
    }
}
