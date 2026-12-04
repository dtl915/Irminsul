package use_case.gateway;

import entity.Conversation;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;

/**
 * Gateway to the large language model that expands concepts, rewrites
 * overviews and answers questions. Every method may throw
 * {@link LLMException} or {@link MissingSettingsException}.
 */
public interface LLMGateway {

    /**
     * Expands a node: an overview, up to 5 prerequisite titles and up to 5
     * child titles. The gateway builds what the model is told about the node,
     * and if the model returns more than 5 prerequisites or children it asks
     * once more for a shorter expansion (UC-1 4a); the second answer is used
     * as is, even if it is still too long.
     *
     * <p>The returned titles are cleaned up: no null or blank titles, and no
     * spaces around them. No title repeats, ignoring case, the node's own
     * title, the title of one of its existing prerequisites or children, or
     * another returned title. The lists may be empty but are never null.
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node to expand
     * @return the overview, which is never blank, and the titles of the
     *         prerequisite and child nodes
     * @throws LLMException             if the service still fails after retries
     *                                  or returns no overview
     * @throws MissingSettingsException if no provider is configured
     */
    ExpansionResult expand(Topic topic, String nodeId);

    /**
     * A new overview for the concept, consistent with its current child nodes.
     *
     * @param context what the model needs to know about the concept
     * @return the new overview, in markdown
     * @throws LLMException             if the service still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    String regenerate(ConceptContext context);

    /**
     * Answers a follow-up question about the concept. The gateway sends the
     * most recent messages that fit the model's context window.
     *
     * @param context      the concept's title and overview
     * @param conversation the concept's conversation so far
     * @param question     the user's question
     * @return the answer, in markdown
     * @throws LLMException             if the service still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    String askQuestion(ConceptContext context, Conversation conversation, String question);
}