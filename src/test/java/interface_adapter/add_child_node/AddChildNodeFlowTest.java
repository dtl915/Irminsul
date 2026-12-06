package interface_adapter.add_child_node;   // same package as RenameNodeFlowTest's counterpart

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import java.util.List;

import use_case.add_child_node.AddChildNodeInteractor;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Controller -> interactor -> presenter -> view models, with an in-memory repository. */
class AddChildNodeFlowTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** Starts the use case, as the view would. */
    private AddChildNodeController controller;

    /** The topic used in the test. */
    private Topic topic;
    /** The topic's root. */
    private ConceptNode root;
    /** The root's child. */
    private ConceptNode child;

    @BeforeEach
    void setUp() {
        // A saved topic: Recursion -> Base case
        repository = new InMemoryTopicRepository(new InMemoryConversationRepository());
        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        repository.save(topic);

        // The screen: graph shows both nodes, detail panel has Recursion open
        topicViewModel = new TopicViewModel();
        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto("t",
                root.getId(),
                List.of(NodeDto.from(root), NodeDto.from(child)),
                List.of(EdgeDto.from(new Edge(root.getId(), child.getId()))))));
        nodeDetailViewModel = new NodeDetailViewModel();
        nodeDetailViewModel.setState(NodeDetailViewState.empty().withNewOpenedNode(
                NodeDto.from(root), List.of(), List.of(NodeDto.from(child))));

        controller = new AddChildNodeController(new AddChildNodeInteractor(repository,
                new AddChildNodePresenter(topicViewModel, nodeDetailViewModel)));
    }

    /**
     * Finds the one node on the graph that wasn't there at the start.
     *
     * @return its ID
     */
    private String newNodeId() {
        for (NodeDto n : topicViewModel.getState().topic().nodes()) {
            if (!n.nodeId().equals(root.getId()) && !n.nodeId().equals(child.getId())) {
                return n.nodeId();
            }
        }
        return null;
    }

    private Topic stored() {
        return repository.loadTopic(topic.getId());
    }

    @Test
    void addingUnderOpenNodeUpdatesGraphPanelAndStorage() {
        controller.execute(root.getId(), "Tail recursion");

        String newId = newNodeId();
        assertNotNull(newId);

        // graph
        assertEquals(3, topicViewModel.getState().topic().nodes().size());
        assertTrue(topicViewModel.getState().topic().edges()
                .contains(EdgeDto.from(new Edge(root.getId(), newId))));

        // detail panel (Recursion is open, so its children list grows)
        List<NodeDto> children = nodeDetailViewModel.getState().openedChildren();
        assertEquals(2, children.size());
        assertEquals("Tail recursion", children.get(1).title());
        assertNull(nodeDetailViewModel.getState().errorMessage());

        // storage
        assertEquals("Tail recursion", stored().getNode(newId).getTitle());
        assertTrue(stored().getEdges().contains(new Edge(root.getId(), newId)));
    }

    @Test
    void addingUnderANodeThatIsNotOpenLeavesPanelListUnchanged() {
        controller.execute(child.getId(), "Factorial example");

        String newId = newNodeId();
        assertTrue(topicViewModel.getState().topic().edges()
                .contains(EdgeDto.from(new Edge(child.getId(), newId))));
        assertEquals(List.of(NodeDto.from(child)), nodeDetailViewModel.getState().openedChildren());
        assertTrue(stored().getEdges().contains(new Edge(child.getId(), newId)));
    }
}
