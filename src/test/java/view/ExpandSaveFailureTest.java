package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Topic;
import interface_adapter.expand_node.ExpandNodeController;
import interface_adapter.expand_node.ExpandNodePresenter;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.notice.NoticeViewModel;
import use_case.exceptions.RepositoryException;
import use_case.expand_node.ExpandNodeInteractor;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.share.TopicDto;
import view.components.MessageBanner;

/**
 * UC-2 with UC-12 3a, from the controller to the graph's banner: the expansion
 * works but the save fails. The user must see the new nodes and a save
 * warning, never "Couldn't expand … Your graph hasn't changed." or Retry.
 */
class ExpandSaveFailureTest {

    /** The message the interactor gives when the topic can't be saved. */
    private static final String SAVE_MESSAGE = "Couldn't save your changes";

    /** The topic repository, whose saves fail once the topic is open. */
    private FailingSaveRepository topics;
    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** Starts the expansion, as the graph would. */
    private ExpandNodeController controller;
    /** The id of the node the test expands. */
    private String subgroupsId;

    /** Opens a topic "Groups" with one unexpanded child, "Subgroups", then makes every save fail. */
    @BeforeEach
    void setUp() {
        topics = new FailingSaveRepository();
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();

        ConceptNode root = new ConceptNode("Groups");
        root.setOverview("A group is a set with an associative operation.");
        root.markVisited();
        root.markExpanded();
        Topic topic = new Topic("Groups", root);
        ConceptNode subgroups = new ConceptNode("Subgroups");
        topic.addChild(root.getId(), subgroups);
        subgroupsId = subgroups.getId();
        topics.save(topic);
        topics.failSaves = true;

        TopicDto shown = TopicDto.from(topic);
        topicVm.setState(TopicViewState.empty().withTopic(shown));

        FakeLLMGateway llm = new FakeLLMGateway();
        ExpansionResult result = new ExpansionResult("Subsets closed under the operation.",
                List.of("Sets"), List.of("Normal subgroups", "Cyclic subgroups"));
        llm.expansions().add(result);

        ExpandNodePresenter presenter = new ExpandNodePresenter(topicVm, detailVm, new NoticeViewModel());
        ExpandNodeInteractor interactor = new ExpandNodeInteractor(topics, llm, presenter);
        controller = new ExpandNodeController(interactor);
    }

    /** The new nodes are shown, the message is the save message, and no retry is offered. */
    @Test
    void saveFailureShowsTheNewNodesWithASaveWarningAndNoRetry() {
        controller.execute(subgroupsId);

        TopicViewState graph = topicVm.getState();
        assertEquals(5, graph.topic().nodes().size());
        assertEquals(subgroupsId, graph.selectedNodeId());
        assertEquals(subgroupsId, detailVm.getState().openedNode().nodeId());

        assertEquals(SAVE_MESSAGE, graph.saveWarning());
        assertNull(graph.errorMessage());

        TopicBanner banner = TopicBanner.forSaveWarning(graph.saveWarning());
        assertEquals(MessageBanner.Kind.WARNING, banner.kind());
        assertTrue(banner.text().startsWith(SAVE_MESSAGE));
        assertFalse(banner.offersRetry());
        assertFalse(banner.text().contains("Couldn't expand"));
        assertFalse(banner.text().contains(TopicBanner.UNCHANGED));
    }

    /** A topic repository whose saves can be made to fail. */
    private static final class FailingSaveRepository extends InMemoryTopicRepository {
        /** Whether every save throws. */
        private boolean failSaves;

        FailingSaveRepository() {
            super(new InMemoryConversationRepository());
        }

        @Override
        public void save(Topic topic) {
            if (failSaves) {
                throw new RepositoryException("disk full", null);
            }
            super.save(topic);
        }
    }
}
