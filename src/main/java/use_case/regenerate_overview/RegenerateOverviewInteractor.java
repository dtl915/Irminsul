package use_case.regenerate_overview;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConceptContext;
import use_case.gateway.LLMGateway;
import use_case.gateway.TopicRepository;
import use_case.share.ContextBuilder;

/**
 * Interactor of use case UC-4, "Regenerate a Concept's Overview". Replaces an
 * expanded node's overview with a new one from the LLM; its prerequisites and
 * children are left untouched (C14, C16).
 *
 * <p>If the LLM fails, the old overview is kept (3a). If only the save fails,
 * the new overview stays in memory and is still shown, and a save error is
 * shown on top (UC-12 3a: alert the user and keep the in-memory graph intact).
 */
public class RegenerateOverviewInteractor implements RegenerateOverviewInputBoundary {

    /** Shown when no topic is open. */
    static final String NO_TOPIC_MESSAGE = "No topic is open";
    /** Shown when the node has been deleted. */
    static final String NODE_NOT_FOUND_MESSAGE = "This concept no longer exists";
    /** Shown when the node has no overview to regenerate yet. */
    static final String NOT_EXPANDED_MESSAGE = "Only an expanded concept's overview can be regenerated";
    /** Shown when the LLM call fails. */
    static final String LLM_FAILED_MESSAGE = "Couldn't regenerate the overview. Please try again.";
    /** Shown when the new overview can't be saved. */
    static final String SAVE_FAILED_MESSAGE = "Couldn't save your changes";

    /** Where the topic is read from and saved to. */
    private final TopicRepository topicRepo;
    /** Writes the new overview. */
    private final LLMGateway llm;
    /** Builds the concept's context for the prompt. */
    private final ContextBuilder contextBuilder;
    /** Where the results are sent. */
    private final RegenerateOverviewOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param topicRepo      the repository holding the current topic
     * @param llm            the LLM that writes the new overview
     * @param contextBuilder builds what the LLM is told about the node
     * @param presenter      the output boundary to report to
     */
    public RegenerateOverviewInteractor(TopicRepository topicRepo, LLMGateway llm,
            ContextBuilder contextBuilder, RegenerateOverviewOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.llm = llm;
        this.contextBuilder = contextBuilder;
        this.presenter = presenter;
    }

    /**
     * Regenerates the overview of a node of the current topic. Fails without
     * calling the LLM if no topic is open, the node does not exist, or the
     * node is not expanded yet. Opens the settings screen if no provider is
     * configured.
     *
     * @param inputData the id of the node whose overview to regenerate
     */
    @Override
    public void execute(RegenerateOverviewInputData inputData) {
        Topic topic;
        try {
            topic = topicRepo.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView(NO_TOPIC_MESSAGE);
            return;
        }

        ConceptNode node;
        try {
            node = topic.getNode(inputData.nodeId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView(NODE_NOT_FOUND_MESSAGE);
            return;
        }
        if (!hasOverviewToRegenerate(node)) {
            presenter.prepareFailView(NOT_EXPANDED_MESSAGE);
            return;
        }

        String newOverview = requestNewOverview(topic, node);
        if (newOverview == null) {
            return;
        }

        node.setOverview(newOverview);
        boolean saved = trySave(topic);

        RegenerateOverviewOutputData outputData = new RegenerateOverviewOutputData(node.getId(), newOverview);
        presenter.prepareSuccessView(outputData);
        if (!saved) {
            presenter.prepareFailView(SAVE_FAILED_MESSAGE);
        }
    }

    /**
     * Checks the precondition of UC-4: the node has been expanded and already
     * has an overview.
     *
     * @param node the node to check
     * @return true if the node's overview can be regenerated
     */
    private static boolean hasOverviewToRegenerate(ConceptNode node) {
        String overview = node.getOverview();
        boolean hasOverview = overview != null && !overview.isBlank();
        return node.isExpanded() && hasOverview;
    }

    /**
     * Asks the LLM for a new overview. On failure, the matching view is
     * presented and null is returned, so the old overview is kept.
     *
     * @param topic the current topic
     * @param node  the node whose overview to regenerate
     * @return the new overview, or null if the request failed
     */
    private String requestNewOverview(Topic topic, ConceptNode node) {
        ConceptContext context = contextBuilder.build(topic, node.getId());
        String newOverview;
        try {
            newOverview = llm.regenerate(context);
        } catch (MissingSettingsException e) {
            presenter.prepareMissingSettingsView();
            return null;
        } catch (LLMException e) {
            presenter.prepareFailView(LLM_FAILED_MESSAGE);
            return null;
        }

        if (newOverview == null || newOverview.isBlank()) {
            presenter.prepareFailView(LLM_FAILED_MESSAGE);
            return null;
        }
        return newOverview;
    }

    /**
     * Saves the topic.
     *
     * @param topic the topic to save
     * @return false if the save failed, true otherwise
     */
    private boolean trySave(Topic topic) {
        try {
            topicRepo.save(topic);
            return true;
        } catch (RepositoryException e) {
            return false;
        }
    }
}
