package interface_adapter.rename_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import data_access.InMemoryTopicRepository;
import data_access.InMemoryConversationRepository;
import use_case.rename_node.RenameNodeInteractor;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

// Controller -> interactor -> presenter -> view model, with an in-memory repository.
class RenameNodeFlowTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** Starts the use case, as the view would. */
    private RenameNodeController controller;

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

        // The screen as it would look: graph shows both nodes, detail panel has the
        // child open
        topicViewModel = new TopicViewModel();
        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto("t",
                root.getId(), List.of(NodeDto.from(root), NodeDto.from(child)), List.of())));
        nodeDetailViewModel = new NodeDetailViewModel();
        nodeDetailViewModel.setState(NodeDetailViewState.empty().withNewOpenedNode(
                NodeDto.from(child), List.of(NodeDto.from(root)), List.of()));

        controller = new RenameNodeController(new RenameNodeInteractor(repository,
                new RenameNodePresenter(topicViewModel, nodeDetailViewModel)));
    }

    private String graphTitle(String nodeId) {
        for (NodeDto n : topicViewModel.getState().topic().nodes()) {
            if (n.nodeId().equals(nodeId)) {
                return n.title();
            }
        }
        return null;
    }

    private String storedTitle(String nodeId) {
        return repository.loadTopic(topic.getId()).getNode(nodeId).getTitle();
    }

    @Test
    void renameUpdatesGraphDetailPanelAndStorage() {
        controller.execute(child.getId(), "Stopping condition");

        assertEquals("Stopping condition", graphTitle(child.getId()));
        assertEquals("Stopping condition", nodeDetailViewModel.getState().openedNode().title());
        assertEquals("Stopping condition", storedTitle(child.getId()));
        assertNull(nodeDetailViewModel.getState().errorMessage());
    }

    @Test
    void renamingANeighbourUpdatesTheDetailPanelList() {
        controller.execute(root.getId(), "Recursion basics");

        NodeDetailViewState detail = nodeDetailViewModel.getState();
        assertEquals("Base case", detail.openedNode().title());
        assertEquals("Recursion basics", detail.openedPrereqs().get(0).title());
        assertEquals("Recursion basics", graphTitle(root.getId()));
    }

    @Test
    void blankTitleShowsErrorAndChangesNothing() {
        controller.execute(child.getId(), "   ");

        assertEquals("Title can't be empty.", nodeDetailViewModel.getState().errorMessage());
        assertEquals("Base case", graphTitle(child.getId()));
        assertEquals("Base case", nodeDetailViewModel.getState().openedNode().title());
        assertEquals("Base case", storedTitle(child.getId()));
    }

    @Test
    void unknownNodeShowsErrorAndChangesNothing() {
        controller.execute("no-such-node", "New title");

        assertEquals("Concept not found.", nodeDetailViewModel.getState().errorMessage());
        assertEquals("Base case", graphTitle(child.getId()));
        assertEquals("Base case", storedTitle(child.getId()));
    }
}
