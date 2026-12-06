package use_case.share;

import entity.Topic;
import use_case.gateway.ConceptContext;

/** Strategy for building what the LLM needs to know about a node. */
public interface ContextBuilder {
    /**
     * Builds the context for a node.
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node
     * @return the context to send to the LLM
     */
    ConceptContext build(Topic topic, String nodeId);
}
