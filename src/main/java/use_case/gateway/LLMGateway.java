package use_case.gateway;

import entity.Conversation;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;

/**
 * Gateway to the large language model that expands concepts, rewrites
 * overviews and answers questions. Every method may throw
 * {@link LLMException} or {@link MissingSettingsException}.
 */
public interface LLMGateway {

    /**
     * Expands a concept: generating an overview, up to 5 prerequisite nodes and up
     * to 5 child nodes.
     *
     * @param context what the model needs to know about the concept
     * @return the overview, the titles of the prerequisite nodes and the titles of
     *         the child nodes
     * @throws LLMException             if the service still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    ExpansionResult expand(ConceptContext context);

    /**
     * Asks again after an expansion returned more than 5 prerequisite nodes or
     * more than 5 child nodes, requesting at most 5 of each. The caller accepts
     * the returned result as is, even if it still exceeds the limit.
     *
     * @param context        what the model needs to know about the concept
     * @param previousResult the expansion that exceeded the limit
     * @return the revised expansion result
     * @throws LLMException             if the service still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    ExpansionResult reExpand(ConceptContext context, ExpansionResult previousResult);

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