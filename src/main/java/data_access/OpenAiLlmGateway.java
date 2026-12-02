package data_access;

import java.util.List;

import entity.Conversation;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.ContextBuilder;

/**
 * {@link LLMGateway} backed by an OpenAI-compatible chat API.
 *
 * <p>The interactors call one method per request. This class builds what the
 * model is told about the node, asks again when an expansion is too long
 * (UC-1 4a) and cleans up the titles the model returns, so that the
 * interactors don't have to.
 */
public class OpenAiLlmGateway implements LLMGateway {

    /** The most prerequisites or children an expansion should have (C10). */
    static final int MAX_NEIGHBOURS = 5;

    private final ContextBuilder expansionContextBuilder;

    /** Creates the gateway. A node is expanded from its title, overview and child titles. */
    public OpenAiLlmGateway() {
        this(new ChildTitlesContextBuilder());
    }

    /**
     * Creates the gateway.
     *
     * @param expansionContextBuilder builds what the model is told about a node to expand
     */
    public OpenAiLlmGateway(ContextBuilder expansionContextBuilder) {
        this.expansionContextBuilder = expansionContextBuilder;
    }

    /**
     * Expands a node. If the first expansion has more than
     * {@value #MAX_NEIGHBOURS} prerequisites or children, asks once more for a
     * shorter one (UC-1 4a).
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node to expand
     * @return the expansion, with cleaned-up titles
     * @throws LLMException             if the request fails or returns no overview
     * @throws MissingSettingsException if no provider is configured
     */
    @Override
    public ExpansionResult expand(Topic topic, String nodeId) {
        ConceptContext context = expansionContextBuilder.build(topic, nodeId);
        ExpansionResult raw = requestExpansion(context);
        if (!hasOverview(raw)) {
            throw new LLMException("The model returned no overview", null);
        }

        ExpansionResult first = cleaned(raw);
        if (!isTooLong(first)) {
            return first;
        }
        return requestShorterExpansion(context, first);
    }

    /**
     * Asks the model once for an expansion with at most
     * {@value #MAX_NEIGHBOURS} prerequisites and children (UC-1 4a). The
     * revised result is accepted as is, even if it is still too long. If the
     * second request fails or returns no overview, the first expansion is
     * used instead.
     *
     * @param context what the model was told about the node
     * @param tooLong the first expansion, which had too many nodes
     * @return the expansion to use, with cleaned-up titles
     */
    private ExpansionResult requestShorterExpansion(ConceptContext context, ExpansionResult tooLong) {
        ExpansionResult revised;
        try {
            revised = requestReExpansion(context, tooLong);
        } catch (LLMException | MissingSettingsException e) {
            return tooLong;
        }

        if (!hasOverview(revised)) {
            return tooLong;
        }
        return cleaned(revised);
    }

    /**
     * Sends one expansion request to the model.
     *
     * @param context what the model needs to know about the node
     * @return the model's expansion, as parsed, possibly with blank titles
     * @throws LLMException             if the service still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    protected ExpansionResult requestExpansion(ConceptContext context) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Sends one request asking for a shorter version of an expansion, with at
     * most {@value #MAX_NEIGHBOURS} prerequisites and children.
     *
     * @param context        what the model needs to know about the node
     * @param previousResult the expansion that had too many nodes
     * @return the model's revised expansion, as parsed, possibly with blank titles
     * @throws LLMException             if the service still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    protected ExpansionResult requestReExpansion(ConceptContext context, ExpansionResult previousResult) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public String regenerate(ConceptContext context) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public String askQuestion(ConceptContext context, Conversation conversation, String question) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Tells whether the model returned an expansion with an overview.
     *
     * @param expansion the model's result, possibly null
     * @return true if it has a non-blank overview
     */
    private static boolean hasOverview(ExpansionResult expansion) {
        if (expansion == null) {
            return false;
        }
        String overview = expansion.overview();
        return overview != null && !overview.isBlank();
    }

    /**
     * Tells whether an expansion has more prerequisites or children than
     * allowed (C10).
     *
     * @param expansion an expansion with cleaned-up titles
     * @return true if either list is longer than {@value #MAX_NEIGHBOURS}
     */
    private static boolean isTooLong(ExpansionResult expansion) {
        int prereqCount = expansion.prereqs().size();
        int childCount = expansion.children().size();
        return prereqCount > MAX_NEIGHBOURS || childCount > MAX_NEIGHBOURS;
    }

    /**
     * Cleans up the titles of an expansion.
     *
     * @param expansion the model's result, with an overview
     * @return the same overview with only the usable titles
     */
    private static ExpansionResult cleaned(ExpansionResult expansion) {
        List<String> prereqs = titlesOf(expansion.prereqs());
        List<String> children = titlesOf(expansion.children());
        return new ExpansionResult(expansion.overview(), prereqs, children);
    }

    /**
     * Cleans up a list of titles from the model: drops null and blank titles
     * and strips the rest.
     *
     * @param titles the titles, possibly null
     * @return the usable titles, in the same order
     */
    private static List<String> titlesOf(List<String> titles) {
        if (titles == null) {
            return List.of();
        }
        return titles.stream()
                .filter(title -> title != null && !title.isBlank())
                .map(String::strip)
                .toList();
    }
}
