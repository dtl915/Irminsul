package use_case.share;

import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.gateway.ConceptContext;

/**
 * Builds the context for regenerating a node's overview (UC-4): the node's
 * title and the titles of its direct children only (C15), so the new overview
 * stays consistent with the sub-concepts the user already sees.
 *
 * <p>The old overview is not sent: it is being replaced, and the spec sends
 * only the children's titles as context. Prerequisites are not sent either.
 */
public class ChildTitlesContextBuilder implements ContextBuilder {

    /**
     * Builds the context for a node from its title and its children's titles.
     * The context's overview is left empty.
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node
     * @return the title and the children's titles, with an empty overview
     * @throws IllegalArgumentException if the node does not exist in the topic
     */
    @Override
    public ConceptContext build(Topic topic, String nodeId) {
        ConceptNode node = topic.getNode(nodeId);
        List<String> childTitles = topic.getChildren(nodeId).stream()
                .map(ConceptNode::getTitle)
                .toList();
        return new ConceptContext(node.getTitle(), "", childTitles);
    }
}
