package use_case.expand_node;

import java.util.ArrayList;
import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;
import use_case.gateway.TopicRepository;
import use_case.share.ContextBuilder;
import use_case.share.EdgeDto;
import use_case.share.ExpansionHelper;
import use_case.share.ExpansionHelper.AddedNodes;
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
    /** Shown when the LLM fails or returns no overview (UC-2 sequence diagram). */
    static final String SERVICE_FAILED = "Couldn't reach the AI service";
    /** Shown when the topic can't be saved (UC-12 sequence diagram). */
    static final String SAVE_FAILED = "Couldn't save your changes";

    private final TopicRepository topicRepo;
    private final LLMGateway llm;
    private final ContextBuilder contextBuilder;
    private final ExpandNodeOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param topicRepo      the repository holding the current topic
     * @param llm            the LLM that expands the node
     * @param contextBuilder builds what the LLM is told about the node
     * @param presenter      the output boundary to report to
     */
    public ExpandNodeInteractor(TopicRepository topicRepo, LLMGateway llm,
            ContextBuilder contextBuilder, ExpandNodeOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.llm = llm;
        this.contextBuilder = contextBuilder;
        this.presenter = presenter;
    }

    /**
     * Expands a node of the current topic by one level. Fails if no topic is
     * open, or if the node doesn't exist or is already expanded. If no LLM
     * provider is set, the settings screen is requested; if the LLM fails or
     * returns no overview, an error is shown and the graph is left unchanged.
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

        AddedNodes added = ExpansionHelper.addExpansion(topic, node, expansion);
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
     * Asks the LLM to expand the node. If the result has more than
     * {@value ExpansionHelper#MAX_NEIGHBOURS} prerequisites or children, asks
     * once more for a shorter one (UC-2 3a). On failure the matching view is
     * presented here: the settings screen if no provider is set, or an error
     * if the service fails or returns no overview (UC-2 3c).
     *
     * @param topic the current topic
     * @param node  the node to expand
     * @return the expansion, or null if there is none (already presented)
     */
    private ExpansionResult requestExpansion(Topic topic, ConceptNode node) {
        ConceptContext context = contextBuilder.build(topic, node.getId());
        ExpansionResult expansion;
        try {
            expansion = llm.expand(context);
        } catch (MissingSettingsException e) {
            presenter.prepareMissingSettingsView();
            return null;
        } catch (LLMException e) {
            presenter.prepareFailView(SERVICE_FAILED);
            return null;
        }

        if (!ExpansionHelper.hasOverview(expansion)) {
            presenter.prepareFailView(SERVICE_FAILED);
            return null;
        }
        if (ExpansionHelper.isTooLong(expansion)) {
            return ExpansionHelper.requestShorter(llm, context, expansion);
        }
        return expansion;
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
