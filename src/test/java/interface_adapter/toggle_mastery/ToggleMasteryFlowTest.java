package interface_adapter.toggle_mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.ConceptNode.States;
import entity.Topic;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import use_case.toggle_mastery.ToggleMasteryInteractor;

/** Controller -> interactor -> presenter -> view models, with an in-memory repository. */
class ToggleMasteryFlowTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** Starts the use case, as the view would. */
    private ToggleMasteryController controller;

    /** The topic used in the test. */
    private Topic topic;
    /** The topic's root. */
    private ConceptNode root;
    /** The root's child. */
    private ConceptNode child;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTopicRepository(new InMemoryConversationRepository());
        root = new ConceptNode("Recursion");
        child = new ConceptNode("Base case");
        topic = new Topic("Recursion", root);
        topic.addChild(root.getId(), child);
        repository.save(topic);

        topicViewModel = new TopicViewModel();
        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto("t",
                root.getId(), List.of(NodeDto.from(root), NodeDto.from(child)), List.of())));
        nodeDetailViewModel = new NodeDetailViewModel();
        nodeDetailViewModel.setState(NodeDetailViewState.empty().withNewOpenedNode(
                NodeDto.from(child), List.of(NodeDto.from(root)), List.of()));

        controller = new ToggleMasteryController(new ToggleMasteryInteractor(repository,
                new ToggleMasteryPresenter(nodeDetailViewModel, topicViewModel)));
    }

    private String graphState(String nodeId) {
        for (NodeDto n : topicViewModel.getState().topic().nodes()) {
            if (n.nodeId().equals(nodeId)) {
                return n.state();
            }
        }
        return null;
    }

    private States storedState(String nodeId) {
        return repository.loadTopic(topic.getId()).getNode(nodeId).getState();
    }

    @Test
    void toggleOnUpdatesGraphDetailPanelAndStorage() {
        controller.execute(child.getId());

        assertEquals("MASTERED", graphState(child.getId()));
        assertEquals("MASTERED", nodeDetailViewModel.getState().openedNode().state());
        assertEquals(States.MASTERED, storedState(child.getId()));
    }

    @Test
    void toggleTwiceUnmasters() {
        controller.execute(child.getId());
        controller.execute(child.getId());

        assertEquals("VISITED", graphState(child.getId()));
        assertEquals("VISITED", nodeDetailViewModel.getState().openedNode().state());
        assertEquals(States.VISITED, storedState(child.getId()));
    }

    @Test
    void togglingANeighbourUpdatesTheDetailPanelList() {
        controller.execute(root.getId());

        assertEquals("MASTERED", nodeDetailViewModel.getState().openedPrereqs().get(0).state());
        assertEquals("UNVISITED", nodeDetailViewModel.getState().openedNode().state());
    }

    @Test
    void unknownNodeShowsErrorAndChangesNothing() {
        controller.execute("no-such-node");

        assertEquals("Concept not found", topicViewModel.getState().errorMessage());
        assertEquals("UNVISITED", graphState(child.getId()));
        assertEquals(States.UNVISITED, storedState(child.getId()));
    }
}
