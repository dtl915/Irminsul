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
    /**
     * Shown when the node doesn't exist or is already expanded (UC-2 sequence
     * diagram).
     */
    static final String CANNOT_EXPAND = "This concept can't be expanded";
    /** Shown when the LLM fails (UC-2 sequence diagram). */
    static final String SERVICE_FAILED = "Couldn't reach the AI service";
    /** Shown when the topic can't be saved (UC-12 sequence diagram). */
    static final String SAVE_FAILED = "Couldn't save your changes";

    /** Where the topic is read from and saved to. */
    private final TopicRepository topicRepo;
    /** Generates the node's overview and neighbours. */
    private final LLMGateway llm;
    /** Where the results are sent. */
    private final ExpandNodeOutputBoundary presenter;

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
     * provider is set, a notice offering to open the settings is shown; if the
     * LLM fails, an error is shown and the graph is left unchanged.
     * With zero sub-concepts the node simply becomes a leaf (UC-2 3b).
     *
     * @param inputData the id of the node to expand
     */
    @Override
    public void execute(ExpandNodeInputData inputData) {
        Topic topic = currentTopic();
        if (topic == null) {
            return;
        }
        String nodeId = inputData.nodeId();
        if (!isExpandable(topic, nodeId)) {
            presenter.prepareFailView(CANNOT_EXPAND);
            return;
        }
        ConceptNode node = topic.getNode(nodeId);

        ExpansionResult expansion = requestExpansion(topic, node);
        if (expansion == null) {
            return;
        }

        addExpansion(node, expansion);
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
     * Checks the precondition of UC-2: the node exists and is not yet expanded.
     *
     * @param topic  the current topic
     * @param nodeId the id of the node to expand
     * @return true if the node can be expanded
     */
    private boolean isExpandable(Topic topic, String nodeId) {
        ConceptNode node;
        try {
            node = topic.getNode(nodeId);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return !node.isExpanded();
    }

    /**
     * Asks the LLM to expand the node. The gateway asks again if the result
     * is too long (UC-2 3a), cleans up the titles and fails if there is no
     * overview. On failure the matching view is presented here: a notice with
     * Open Settings if no provider is set, or an error if the service fails
     * (UC-2 3c).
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
     * Adds the expansion to the current topic and presents it. Stores the
     * overview on the node and adds one new unvisited node per prerequisite
     * title (as a parent of the node) and per child title (as a child of the
     * node); with neither, only the overview is stored (UC-2 3b). Then marks
     * the node visited and expanded, saves the topic and presents the result.
     *
     * <p>
     * If only the save fails, the expansion is still shown, with a save
     * warning instead of the success view (UC-12 3a).
     *
     * @param node      the node being expanded
     * @param expansion the LLM's result
     */
    private void addExpansion(ConceptNode node, ExpansionResult expansion) {
        Topic topic = topicRepo.getCurrentTopic();
        String nodeId = node.getId();
        node.setOverview(expansion.overview());

        List<ConceptNode> prereqs = new ArrayList<>();
        for (String prereqTitle : expansion.prereqs()) {
            ConceptNode prereq = new ConceptNode(prereqTitle);
            topic.addPrereq(nodeId, prereq);
            prereqs.add(prereq);
        }

        List<ConceptNode> children = new ArrayList<>();
        for (String childTitle : expansion.children()) {
            ConceptNode child = new ConceptNode(childTitle);
            topic.addChild(nodeId, child);
            children.add(child);
        }

        markVisitedIfUnvisited(node);
        node.markExpanded();
        ExpandNodeOutputData output = outputOf(node, prereqs, children);

        if (!save(topic)) {
            presenter.prepareSaveFailedView(output, SAVE_FAILED);
            return;
        }
        presenter.prepareSuccessView(output);
    }

    /**
     * Marks the node visited if the user hasn't visited it yet. A mastered
     * node stays mastered (P1: progress only moves forward automatically).
     *
     * @param node the node being expanded
     */
    private void markVisitedIfUnvisited(ConceptNode node) {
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
     * @param node     the expanded node
     * @param prereqs  the new prerequisite nodes
     * @param children the new child nodes
     * @return the output data
     */
    private ExpandNodeOutputData outputOf(ConceptNode node, List<ConceptNode> prereqs,
            List<ConceptNode> children) {
        String nodeId = node.getId();
        List<NodeDto> newNodes = new ArrayList<>();
        List<EdgeDto> newEdges = new ArrayList<>();

        for (ConceptNode prereq : prereqs) {
            newNodes.add(NodeDto.from(prereq));
            newEdges.add(new EdgeDto(prereq.getId(), nodeId));
        }
        for (ConceptNode child : children) {
            newNodes.add(NodeDto.from(child));
            newEdges.add(new EdgeDto(nodeId, child.getId()));
        }

        NodeDto nodeDto = NodeDto.from(node);
        return new ExpandNodeOutputData(nodeDto, List.copyOf(newNodes), List.copyOf(newEdges));
    }
}
