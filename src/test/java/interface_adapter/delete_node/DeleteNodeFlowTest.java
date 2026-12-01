package interface_adapter.delete_node;   // same package as your other flow tests

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.*;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import java.time.Instant;
import java.util.*;

import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeInteractor;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Controller -> interactor -> presenter -> view models, with in-memory repositories. */
class DeleteNodeFlowTest {

    private InMemoryConversationRepository conversations;
    private InMemoryTopicRepository repository;
    private TopicViewModel topicViewModel;
    private NodeDetailViewModel nodeDetailViewModel;
    private DeleteNodeController controller;

    // Saved graph:  P -> R -> C -> D   (R is the root)
    private Topic topic;
    private ConceptNode prereq, root, child, grandchild;

    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        repository = new InMemoryTopicRepository(conversations);

        root = new ConceptNode("Recursion");
        prereq = new ConceptNode("Functions");
        child = new ConceptNode("Base case");
        grandchild = new ConceptNode("Stopping condition");
        topic = new Topic("Recursion", root);
        topic.addPrereq(root.getId(), prereq);
        topic.addChild(root.getId(), child);
        topic.addChild(child.getId(), grandchild);
        repository.save(topic);

        // The screen: the whole graph, and the root open in the detail panel
        topicViewModel = new TopicViewModel();
        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto(
                root.getId(),
                List.of(NodeDto.from(prereq), NodeDto.from(root), NodeDto.from(child), NodeDto.from(grandchild)),
                List.of(edgeDto(prereq, root), edgeDto(root, child), edgeDto(child, grandchild)))));
        nodeDetailViewModel = new NodeDetailViewModel();
        nodeDetailViewModel.setState(NodeDetailViewState.empty().withNewOpenedNode(
                NodeDto.from(root), List.of(NodeDto.from(prereq)), List.of(NodeDto.from(child))));

        controller = new DeleteNodeController(new DeleteNodeInteractor(repository,
                new DeleteNodePresenter(topicViewModel, nodeDetailViewModel)));
    }

    private static EdgeDto edgeDto(ConceptNode from, ConceptNode to) {
        return EdgeDto.from(new Edge(from.getId(), to.getId()));
    }

    private Set<String> graphIds() {
        Set<String> ids = new HashSet<>();
        for (NodeDto n : topicViewModel.getState().topic().nodes()) {
            ids.add(n.nodeId());
        }
        return ids;
    }

    private Set<String> storedIds() {
        Set<String> ids = new HashSet<>();
        for (ConceptNode n : repository.loadTopic(topic.getId()).getNodes()) {
            ids.add(n.getId());
        }
        return ids;
    }

    private Set<String> all() {
        return Set.of(prereq.getId(), root.getId(), child.getId(), grandchild.getId());
    }


}
