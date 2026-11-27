package use_case.share;

import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.gateway.ConceptContext;

/**
 * Builds a node's context from its title, its overview and the titles of its
 * direct children only (UC-4, C15): the overview stays consistent with the
 * sub-concepts the user already sees.
 */
public class ChildTitlesContextBuilder implements ContextBuilder {

    @Override
    public ConceptContext build(Topic topic, String nodeId) {
        ConceptNode node = topic.getNode(nodeId);
        List<String> childTitles = topic.getChildren(nodeId).stream()
                .map(ConceptNode::getTitle)
                .toList();
        return new ConceptContext(node.getTitle(), node.getOverview(), childTitles);
    }
}
