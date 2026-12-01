package use_case.share;

import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.gateway.ConceptContext;

/**
 * Builds a node's context from its title and overview only, with no related
 * titles (UC-10): a follow-up question is anchored on the concept itself and
 * its overview, not on the rest of the graph.
 */
public class TitleOverviewContextBuilder implements ContextBuilder {

    /**
     * Builds the context of a node from its title and overview.
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node
     * @return the node's context for the LLM, with an empty list of related titles
     * @throws IllegalArgumentException if the node is not in the topic
     */
    @Override
    public ConceptContext build(Topic topic, String nodeId) {
        ConceptNode node = topic.getNode(nodeId);
        return new ConceptContext(node.getTitle(), node.getOverview(), List.of());
    }
}
