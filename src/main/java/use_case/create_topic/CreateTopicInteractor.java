package use_case.create_topic;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;
import use_case.gateway.TopicRepository;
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

    /** Where the new topic is saved. */
    private final TopicRepository topicRepo;
    /** Generates the root's overview and neighbours. */
    private final LLMGateway llm;
    /** Where the results are sent. */
    private final CreateTopicOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param topicRepo the repository the new topic is saved to
     * @param llm       the LLM that expands the root concept
     * @param presenter the output boundary to report to
     */
    public CreateTopicInteractor(TopicRepository topicRepo, LLMGateway llm,
            CreateTopicOutputBoundary presenter) {
        this.topicRepo = topicRepo;
        this.llm = llm;
        this.presenter = presenter;
    }

    /**
     * Creates a new topic from a root concept title. The title must not be
     * blank (UC-1 2a). If no LLM provider is set, the settings screen is
     * requested; if the LLM fails or returns no overview, an error is shown
     * and nothing is saved.
     *
     * <p>The topic is saved before it is shown (UC-12). If the save fails,
     * only the save error is shown and the topic is not shown.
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

        addExpansion(topic, root, expansion);
        root.markVisited();
        root.markExpanded();
        if (!save(topic)) {
            presenter.prepareFailView(SAVE_FAILED);
            return;
        }

        TopicDto topicDto = TopicDto.from(topic);
        presenter.prepareSuccessView(new CreateTopicOutputData(topicDto));
    }

    /**
     * Asks the LLM to expand the root. The gateway asks again if the result
     * is too long (UC-1 4a) and cleans up the titles. On failure the matching
     * view is presented here: the settings screen if no provider is set, or an
     * error if the service fails.
     *
     * @param topic the new topic
     * @param root  the root node to expand
     * @return the expansion, or null if there is none (already presented)
     */
    private ExpansionResult requestExpansion(Topic topic, ConceptNode root) {
        try {
            return llm.expand(topic, root.getId());
        } catch (MissingSettingsException e) {
            presenter.prepareMissingSettingsView();
        } catch (LLMException e) {
            presenter.prepareFailView(SERVICE_FAILED);
        }
        return null;
    }

    /**
     * Stores the overview on the root and adds one new unvisited node per
     * prerequisite title (as a parent of the root) and per child title (as a
     * child of the root). With no prerequisites and no children, only the
     * overview is stored (UC-1 4b).
     *
     * @param topic     the new topic
     * @param root      its root node
     * @param expansion the LLM's result
     */
    private static void addExpansion(Topic topic, ConceptNode root, ExpansionResult expansion) {
        root.setOverview(expansion.overview());
        String rootId = root.getId();

        for (String prereqTitle : expansion.prereqs()) {
            ConceptNode prereq = new ConceptNode(prereqTitle);
            topic.addPrereq(rootId, prereq);
        }
        for (String childTitle : expansion.children()) {
            ConceptNode child = new ConceptNode(childTitle);
            topic.addChild(rootId, child);
        }
    }

    /**
     * Saves the topic.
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
