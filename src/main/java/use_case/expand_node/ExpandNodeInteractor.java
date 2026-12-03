package use_case.expand_node;

import java.util.ArrayList;
import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;
import use_case.gateway.TopicRepository;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;

/**
 * Interactor of use case UC-2, "Expand a Concept Node (One Level)".
 * Asks the LLM to expand an unexpanded node of the current topic, stores the
 * overview on the node, adds the returned prerequisites as its parents and
 * sub-concepts as its children, marks the node visited and expanded, and
 * saves the topic. If the LLM fails, the graph is left unchanged (UC-2 3c).
 */
public class ExpandNodeInteractor implements ExpandNodeInputBoundary {

    /** Shown when no topic is open. */
    static final String NO_TOPIC = "No topic is open";
    /** Shown when the node doesn't exist or is already expanded (UC-2 sequence diagram). */
    static final String CANNOT_EXPAND = "This concept can't be expanded";
    /** Shown when the LLM fails (UC-2 sequence diagram). */
    static final String SERVICE_FAILED = "Couldn't reach the AI service";
    /** Shown when the topic can't be saved (UC-12 sequence diagram). */
    static final String SAVE_FAILED = "Couldn't save your changes";

    private final TopicRepository topicRepo;
    private final LLMGateway llm;
    private final ExpandNodeOutputBoundary presenter;

    /**
     * The nodes an expansion added to the topic.
     *
     * @param prereqs  the new prerequisite nodes, now parents of the expanded node
     * @param children the new child nodes of the expanded node
     */
    private record AddedNodes(List<ConceptNode> prereqs, List<ConceptNode> children) {
    }

    /**
     * Creates the interactor.
     *
     * @param topicRepo the repository holding the current topic
     * @param llm       the LLM that expands the node
     * @param presenter the output boundary to report to
     */
    public ExpandNodeInteractor(TopicRepository topicRepo, LLMGateway llm,
            ExpandNodeOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.llm = llm;
        this.presenter = presenter;
    }

    /**
     * Expands a node of the current topic by one level. Fails if no topic is
     * open, or if the node doesn't exist or is already expanded. If no LLM
     * provider is set, the settings screen is requested; if the LLM fails, an
     * error is shown and the graph is left unchanged.
     * With zero sub-concepts the node simply becomes a leaf (UC-2 3b).
     *
     * <p>If only the save fails, the expansion is still shown and then a save
     * error is shown on top (UC-12 3a: alert the user and keep the in-memory
     * graph intact).
     *
     * @param inputData the id of the node to expand
     */
    @Override
    public void execute(ExpandNodeInputData inputData) {
        Topic topic = currentTopic();
        if (topic == null) {
            return;
        }
        ConceptNode node = expandableNode(topic, inputData.nodeId());
        if (node == null) {
            return;
        }

        ExpansionResult expansion = requestExpansion(topic, node);
        if (expansion == null) {
            return;
        }

        AddedNodes added = addExpansion(topic, node, expansion);
        markVisitedIfUnvisited(node);
        node.markExpanded();
        boolean saved = save(topic);

        presenter.prepareSuccessView(outputOf(node, added));
        if (!saved) {
            presenter.prepareFailView(SAVE_FAILED);
        }
    }

    /**
     * Returns the current topic, or presents an error if none is open.
     *
     * @return the current topic, or null if none is open (already presented)
     */
    private Topic currentTopic() {
        try {
            return topicRepo.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView(NO_TOPIC);
            return null;
        }
    }

    /**
     * Returns the node to expand, or presents an error if it doesn't exist
     * or is already expanded (the precondition of UC-2).
     *
     * @param topic  the current topic
     * @param nodeId the id of the node to expand
     * @return the node, or null if it can't be expanded (already presented)
     */
    private ConceptNode expandableNode(Topic topic, String nodeId) {
        ConceptNode node;
        try {
            node = topic.getNode(nodeId);
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView(CANNOT_EXPAND);
            return null;
        }

        if (node.isExpanded()) {
            presenter.prepareFailView(CANNOT_EXPAND);
            return null;
        }
        return node;
    }

    /**
     * Asks the LLM to expand the node. The gateway asks again if the result
     * is too long (UC-2 3a), cleans up the titles and fails if there is no
     * overview. On failure the matching view is presented here: the settings
     * screen if no provider is set, or an error if the service fails (UC-2 3c).
     *
     * @param topic the current topic
     * @param node  the node to expand
     * @return the expansion, or null if there is none (already presented)
     */
    private ExpansionResult requestExpansion(Topic topic, ConceptNode node) {
        try {
            return llm.expand(topic, node.getId());
        } catch (MissingSettingsException e) {
            presenter.prepareMissingSettingsView();
        } catch (LLMException e) {
            presenter.prepareFailView(SERVICE_FAILED);
        }
        return null;
    }

    /**
     * Stores the overview on the node and adds one new unvisited node per
     * prerequisite title (as a parent of the node) and per child title (as a
     * child of the node). With no prerequisites and no children, only the
     * overview is stored (UC-2 3b). The node's progress state and expanded
     * flag are left to the caller.
     *
     * @param topic     the current topic
     * @param node      the node being expanded
     * @param expansion the LLM's result
     * @return the nodes that were added
     */
    private static AddedNodes addExpansion(Topic topic, ConceptNode node, ExpansionResult expansion) {
        node.setOverview(expansion.overview());
        String nodeId = node.getId();
        List<ConceptNode> prereqs = new ArrayList<>();
        List<ConceptNode> children = new ArrayList<>();

        for (String prereqTitle : expansion.prereqs()) {
            ConceptNode prereq = new ConceptNode(prereqTitle);
            topic.addPrereq(nodeId, prereq);
            prereqs.add(prereq);
        }
        for (String childTitle : expansion.children()) {
            ConceptNode child = new ConceptNode(childTitle);
            topic.addChild(nodeId, child);
            children.add(child);
        }
        return new AddedNodes(List.copyOf(prereqs), List.copyOf(children));
    }

    /**
     * Marks the node visited if the user hasn't visited it yet. A mastered
     * node stays mastered (P1: progress only moves forward automatically).
     *
     * @param node the node being expanded
     */
    private static void markVisitedIfUnvisited(ConceptNode node) {
        if (node.getState() == ConceptNode.States.UNVISITED) {
            node.markVisited();
        }
    }

    /**
     * Saves the topic. A failed save leaves the in-memory topic as it is.
     *
     * @param topic the topic to save
     * @return false if the save failed, true otherwise
     */
    private boolean save(Topic topic) {
        try {
            topicRepo.save(topic);
        } catch (RepositoryException e) {
            return false;
        }
        return true;
    }

    /**
     * Builds the output: the expanded node, the new nodes (prerequisites
     * first, then children) and the new edges (each prerequisite to the
     * node, then the node to each child).
     *
     * @param node  the expanded node
     * @param added the nodes the expansion added
     * @return the output data
     */
    private static ExpandNodeOutputData outputOf(ConceptNode node, AddedNodes added) {
        String nodeId = node.getId();
        List<NodeDto> newNodes = new ArrayList<>();
        List<EdgeDto> newEdges = new ArrayList<>();

        for (ConceptNode prereq : added.prereqs()) {
            newNodes.add(NodeDto.from(prereq));
            newEdges.add(new EdgeDto(prereq.getId(), nodeId));
        }
        for (ConceptNode child : added.children()) {
            newNodes.add(NodeDto.from(child));
            newEdges.add(new EdgeDto(nodeId, child.getId()));
        }

        NodeDto nodeDto = NodeDto.from(node);
        return new ExpandNodeOutputData(nodeDto, List.copyOf(newNodes), List.copyOf(newEdges));
    }
}
