package data_access;

import java.util.ArrayList;
import java.util.List;

import entity.ConceptNode;
import entity.Topic;

/**
 * What the model is told about a node it is asked to expand (C3): the topic,
 * the node's title, and the titles of its direct prerequisites and of the
 * children it already has. The node's own neighbours are enough to place it in
 * the topic; a whole path to the root is not sent, since a node can have
 * several parents and so several paths.
 *
 * @param topicName     the name of the topic
 * @param title         the title of the node to expand
 * @param prereqTitles  the titles of the node's direct prerequisites (its parents)
 * @param childTitles   the titles of the children the node already has
 */
record ExpansionContext(String topicName, String title, List<String> prereqTitles, List<String> childTitles) {

    /**
     * Reads the context of a node from its topic.
     *
     * @param topic  the topic containing the node
     * @param nodeId the id of the node to expand
     * @return the node's context
     */
    static ExpansionContext of(Topic topic, String nodeId) {
        ConceptNode node = topic.getNode(nodeId);
        List<String> prereqTitles = titlesOf(topic.getPrereqs(nodeId));
        List<String> childTitles = titlesOf(topic.getChildren(nodeId));
        return new ExpansionContext(topic.getName(), node.getTitle(), prereqTitles, childTitles);
    }

    /**
     * Takes the titles of some nodes.
     *
     * @param nodes the nodes
     * @return their titles, in the same order
     */
    private static List<String> titlesOf(List<ConceptNode> nodes) {
        List<String> titles = new ArrayList<>();
        for (ConceptNode node : nodes) {
            titles.add(node.getTitle());
        }
        return titles;
    }
}
