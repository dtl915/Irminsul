package use_case.add_child_node;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import use_case.exceptions.RepositoryException;

import entity.ConceptNode;
import entity.Edge;
import entity.Message;
import entity.Topic;

import java.time.Instant;


class AddChildNodeInteractorTest {

    private InMemoryConversationRepository conversations;
    private InMemoryTopicRepository repository;
    private FakePresenter presenter;
    private AddChildNodeInteractor interactor;

    private Topic topic;
    private ConceptNode root;
    private ConceptNode child;

    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        repository = new InMemoryTopicRepository(conversations);
        presenter = new FakePresenter();
        interactor = new AddChildNodeInteractor(repository, presenter);

        // A saved topic: Recursion -> Base case
        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        repository.save(topic);          // also makes it the current topic
    }

    private Topic stored() {
        return repository.loadTopic(topic.getId());
    }

    private String newNodeId() {
        return presenter.success.newNode().nodeId();
    }

}