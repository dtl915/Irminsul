package interface_adapter.expand_node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryConversationRepository;
import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Topic;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.notice.NoticeViewModel;
import use_case.expand_node.ExpandNodeInteractor;
import use_case.gateway.ExpansionResult;
import use_case.gateway.FakeLLMGateway;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Controller -> interactor -> presenter -> view models for UC-2, with an in-memory repository. */
class ExpandNodeFlowTest {

    /** The topic repository the use case uses. */
    private InMemoryTopicRepository topics;
    /** Stands in for the LLM. */
    private FakeLLMGateway llm;
    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** Starts the use case, as the view would. */
    private ExpandNodeController controller;
    /** The saved topic's id. */
    private String topicId;
    /** The id of the Subgroups node, which the test expands. */
    private String subgroupsId;

    /**
     * Saves and opens a topic whose root "Groups" is expanded and has one
     * unexpanded child, "Subgroups", and shows it on the graph.
     */
    @BeforeEach
    void setUp() {
        topics = new InMemoryTopicRepository(new InMemoryConversationRepository());
        llm = new FakeLLMGateway();
        topicVm = new TopicViewModel();
        detailVm = new NodeDetailViewModel();

        Topic topic = groupsWithSubgroups();
        topics.save(topic);
        topicId = topic.getId();
        TopicDto shown = TopicDto.from(topic);
        topicVm.setState(TopicViewState.empty().withTopic(shown));

        ExpandNodePresenter presenter = new ExpandNodePresenter(topicVm, detailVm, new NoticeViewModel());
        ExpandNodeInteractor interactor = new ExpandNodeInteractor(topics, llm, presenter);
        controller = new ExpandNodeController(interactor);
    }

    /**
     * Builds the starting topic and remembers the id of "Subgroups".
     *
     * @return the topic
     */
    private Topic groupsWithSubgroups() {
        ConceptNode root = new ConceptNode("Groups");
        root.setOverview("A group is a set with an associative operation.");
        root.markVisited();
        root.markExpanded();
        Topic topic = new Topic("Groups", root);

        ConceptNode subgroups = new ConceptNode("Subgroups");
        topic.addChild(root.getId(), subgroups);
        subgroupsId = subgroups.getId();
        return topic;
    }

    /** The expansion is saved, and the graph and detail panel show it. */
    @Test
    void expandsSavesAndShowsTheNode() {
        ExpansionResult result = new ExpansionResult("Subsets closed under the operation.",
                List.of("Sets"), List.of("Normal subgroups", "Cyclic subgroups"));
        llm.expansions().add(result);

        controller.execute(subgroupsId);

        Topic saved = topics.loadTopic(topicId);
        ConceptNode savedNode = saved.getNode(subgroupsId);
        assertTrue(savedNode.isExpanded());
        assertEquals(5, saved.getNodes().size());

        TopicViewState graph = topicVm.getState();
        assertEquals(5, graph.topic().nodes().size());
        assertEquals(subgroupsId, graph.selectedNodeId());
        NodeDto opened = detailVm.getState().openedNode();
        assertEquals("Subsets closed under the operation.", opened.overview());
        assertEquals(2, detailVm.getState().openedPrereqs().size());
        assertEquals(2, detailVm.getState().openedChildren().size());
    }

    /** If the LLM fails, nothing is saved and the graph shows the error. */
    @Test
    void serviceFailureShowsErrorAndSavesNothing() {
        llm.failWithLlmError();

        controller.execute(subgroupsId);

        Topic saved = topics.loadTopic(topicId);
        assertFalse(saved.getNode(subgroupsId).isExpanded());
        assertEquals(2, saved.getNodes().size());
        assertEquals("Couldn't reach the AI service", topicVm.getState().errorMessage());
        assertEquals(2, topicVm.getState().topic().nodes().size());
    }
}
