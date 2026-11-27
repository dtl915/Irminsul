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
 * children are left untouched. On any failure the old overview is kept.
 */
public class RegenerateOverviewInteractor implements RegenerateOverviewInputBoundary {

    private final TopicRepository topicRepo;
    private final LLMGateway llm;
    private final ContextBuilder contextBuilder;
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

    @Override
    public void execute(RegenerateOverviewInputData inputData) {
        Topic topic = topicRepo.getCurrentTopic();
        ConceptNode node;
        try {
            node = topic.getNode(inputData.nodeId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("This concept no longer exists");
            return;
        }
        if (!node.isExpanded() || node.getOverview() == null || node.getOverview().isBlank()) {
            presenter.prepareFailView("Only an expanded concept's overview can be regenerated");
            return;
        }

        ConceptContext context = contextBuilder.build(topic, node.getId());
        String newOverview;
        try {
            newOverview = llm.regenerate(context);
        } catch (MissingSettingsException e) {
            presenter.prepareMissingSettingsView();
            return;
        } catch (LLMException e) {
            presenter.prepareFailView("Couldn't regenerate the overview. Please try again.");
            return;
        }
        if (newOverview == null || newOverview.isBlank()) {
            presenter.prepareFailView("Couldn't regenerate the overview. Please try again.");
            return;
        }

        String oldOverview = node.getOverview();
        node.setOverview(newOverview);
        try {
            topicRepo.save(topic);
        } catch (RepositoryException e) {
            node.setOverview(oldOverview);
            presenter.prepareFailView("Couldn't save the topic");
            return;
        }
        presenter.prepareSuccessView(new RegenerateOverviewOutputData(node.getId(), newOverview));
    }
}
