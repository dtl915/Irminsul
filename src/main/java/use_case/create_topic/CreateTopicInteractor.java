package use_case.create_topic;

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
import use_case.share.ExpansionHelper;
import use_case.share.TopicDto;

/**
 * Interactor of use case UC-1, "Create a New Topic from a Root Concept".
 * Creates a topic whose root node holds the title the user typed, asks the
 * LLM to expand that root, adds the returned prerequisites and children,
 * marks the root visited and expanded, and saves the topic. If the LLM fails,
 * nothing is created (UC-1 4c).
 */
public class CreateTopicInteractor implements CreateTopicInputBoundary {

    /** Shown when the title is blank (UC-1 sequence diagram). */
    static final String EMPTY_TITLE = "Title cannot be empty";
    /** Shown when the LLM fails or returns no overview (UC-1 sequence diagram). */
    static final String SERVICE_FAILED = "Couldn't reach the AI service";
    /** Shown when the topic can't be saved (UC-12 sequence diagram). */
    static final String SAVE_FAILED = "Couldn't save your changes";

    private final TopicRepository topicRepo;
    private final LLMGateway llm;
    private final ContextBuilder contextBuilder;
    private final CreateTopicOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param topicRepo      the repository the new topic is saved to
     * @param llm            the LLM that expands the root concept
     * @param contextBuilder builds what the LLM is told about the root
     * @param presenter      the output boundary to report to
     */
    public CreateTopicInteractor(TopicRepository topicRepo, LLMGateway llm,
            ContextBuilder contextBuilder, CreateTopicOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.llm = llm;
        this.contextBuilder = contextBuilder;
        this.presenter = presenter;
    }

    /**
     * Creates a new topic from a root concept title. The title must not be
     * blank (UC-1 2a). If no LLM provider is set, the settings screen is
     * requested; if the LLM fails or returns no overview, an error is shown
     * and nothing is saved.
     *
     * <p>If only the save fails, the new topic is still shown and then a save
     * error is shown on top (UC-12 3a: alert the user and keep the in-memory
     * graph intact).
     *
     * @param inputData the title of the root concept
     */
    @Override
    public void execute(CreateTopicInputData inputData) {
        String title = inputData.title();
        if (title == null || title.isBlank()) {
            presenter.prepareFailView(EMPTY_TITLE);
            return;
        }
        String rootTitle = title.strip();

        ConceptNode root = new ConceptNode(rootTitle);
        Topic topic = new Topic(rootTitle, root);

        ExpansionResult expansion = requestExpansion(topic, root);
        if (expansion == null) {
            return;
        }

        ExpansionHelper.addExpansion(topic, root, expansion);
        root.markVisited();
        root.markExpanded();
        boolean saved = save(topic);

        TopicDto topicDto = TopicDto.from(topic);
        presenter.prepareSuccessView(new CreateTopicOutputData(topicDto));
        if (!saved) {
            presenter.prepareFailView(SAVE_FAILED);
        }
    }

    /**
     * Asks the LLM to expand the root. If the result has more than
     * {@value ExpansionHelper#MAX_NEIGHBOURS} prerequisites or children, asks
     * once more for a shorter one (UC-1 4a). On failure the matching view is presented
     * here: the settings screen if no provider is set, or an error if the
     * service fails or returns no overview.
     *
     * @param topic the new topic
     * @param root  the root node to expand
     * @return the expansion, or null if there is none (already presented)
     */
    private ExpansionResult requestExpansion(Topic topic, ConceptNode root) {
        ConceptContext context = contextBuilder.build(topic, root.getId());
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
}
