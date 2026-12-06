package interface_adapter.delete_node;   // same package as your other flow tests

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Edge;
import entity.Message;
import entity.Topic;
import interface_adapter.view_model.conversation.ConversationViewModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeInteractor;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Controller -> interactor -> presenter -> view models, with in-memory repositories. */
class DeleteNodeFlowTest {

    /** The conversation repository the use case uses. */
    private InMemoryConversationRepository conversations;
    /** The topic repository the use case uses. */
    private InMemoryTopicRepository repository;
    /** The topic graph's view model. */
    private TopicViewModel topicViewModel;
    /** The node detail panel's view model. */
    private NodeDetailViewModel nodeDetailViewModel;
    /** Starts the use case, as the view would. */
    private DeleteNodeController controller;

    // Saved graph:  P -> R -> C -> D   (R is the root)
    /** The topic used in the test. */
    private Topic topic;
    /** The root's prerequisite. */
    private ConceptNode prereq;
    /** The topic's root. */
    private ConceptNode root;
    /** The root's child. */
    private ConceptNode child;
    /** The child's child. */
    private ConceptNode grandchild;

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
        topicViewModel.setState(TopicViewState.empty().withTopic(new TopicDto("t",
                root.getId(),
                List.of(NodeDto.from(prereq), NodeDto.from(root), NodeDto.from(child), NodeDto.from(grandchild)),
                List.of(edgeDto(prereq, root), edgeDto(root, child), edgeDto(child, grandchild)))));
        nodeDetailViewModel = new NodeDetailViewModel();
        nodeDetailViewModel.setState(NodeDetailViewState.empty().withNewOpenedNode(
                NodeDto.from(root), List.of(NodeDto.from(prereq)), List.of(NodeDto.from(child))));

        controller = new DeleteNodeController(new DeleteNodeInteractor(repository,
                new DeleteNodePresenter(topicViewModel, nodeDetailViewModel,
                        new ConversationViewModel())));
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

    @Test
    void requestShowsWarningAndDeletesNothing() {
        controller.execute(child.getId(), false);

        TopicViewState state = topicViewModel.getState();
        assertTrue(state.hasPendingDelete());
        assertEquals(child.getId(), state.pendingDeleteTargetId());
        Set<String> listed = new HashSet<>();
        for (DeleteConfirmationData d : state.pendingDelete()) {
            listed.add(d.nodeId());
        }
        assertEquals(Set.of(child.getId(), grandchild.getId()), listed);

        assertEquals(all(), graphIds());
        assertEquals(all(), storedIds());
    }

    @Test
    void confirmingDeletesFromGraphPanelStorageAndChats() {
        conversations.appendMessage(child.getId(),
                new Message(Message.Role.USER, "bye", Instant.ofEpochMilli(1)));

        controller.execute(child.getId(), false);   // warning
        controller.execute(child.getId(), true);    // confirm

        Set<String> remaining = Set.of(prereq.getId(), root.getId());
        assertEquals(remaining, graphIds());
        assertEquals(remaining, storedIds());
        assertFalse(topicViewModel.getState().hasPendingDelete());

        NodeDetailViewState detail = nodeDetailViewModel.getState();
        assertEquals(root.getId(), detail.openedNode().nodeId());   // the root stays open
        assertEquals(List.of(), detail.openedChildren());           // its deleted child is gone

        assertTrue(conversations.loadConversation(child.getId()).isEmpty());
    }

    @Test
    void deletingTheOpenNodeClearsThePanel() {
        nodeDetailViewModel.setState(NodeDetailViewState.empty().withNewOpenedNode(
                NodeDto.from(child), List.of(NodeDto.from(root)), List.of(NodeDto.from(grandchild))));

        controller.execute(child.getId(), true);

        assertNull(nodeDetailViewModel.getState().openedNode());
    }

    @Test
    void rootShowsErrorAndNoWarning() {
        controller.execute(root.getId(), false);

        assertEquals("The root concept can't be deleted", nodeDetailViewModel.getState().errorMessage());
        assertFalse(topicViewModel.getState().hasPendingDelete());
        assertEquals(all(), storedIds());
    }

    @Test
    void unknownNodeShowsErrorAndDeletesNothing() {
        controller.execute("no-such-node", true);

        assertEquals("Concept not found", nodeDetailViewModel.getState().errorMessage());
        assertEquals(all(), graphIds());
        assertEquals(all(), storedIds());
    }
}
