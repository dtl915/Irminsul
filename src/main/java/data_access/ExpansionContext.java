package data_access;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import entity.ConceptNode;
import entity.Topic;

/**
 * What the model is told about a node it is asked to expand (C3): the topic,
 * the node's title, the titles of its direct prerequisites and of the
 * children it already has, and the titles of the other nodes in the topic.
 * The node's own neighbours place it in the topic; a whole path to the root
 * is not sent, since a node can have several parents and so several paths.
 * The other titles are sent only so that the model can avoid repeating them,
 * since every returned title becomes a new node (R2).
 *
 * @param topicName    the name of the topic
 * @param title        the title of the node to expand
 * @param prereqTitles the titles of the node's direct prerequisites (its parents)
 * @param childTitles  the titles of the children the node already has
 * @param otherTitles  the titles of every other node in the topic, without repeats
 */
record ExpansionContext(String topicName, String title, List<String> prereqTitles, List<String> childTitles,
        List<String> otherTitles) {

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
        List<String> otherTitles = otherTitlesOf(topic, node, prereqTitles, childTitles);
        return new ExpansionContext(topic.getName(), node.getTitle(), prereqTitles, childTitles, otherTitles);
    }

    /**
     * Collects the titles of the nodes that are neither the node nor one of
     * its neighbours, each title once.
     *
     * @param topic        the topic
     * @param node         the node to expand
     * @param prereqTitles the titles of its prerequisites
     * @param childTitles  the titles of its children
     * @return the other titles, in the topic's order
     */
    private static List<String> otherTitlesOf(Topic topic, ConceptNode node, List<String> prereqTitles,
            List<String> childTitles) {
        Set<String> others = new LinkedHashSet<>();
        for (ConceptNode other : topic.getNodes()) {
            others.add(other.getTitle());
        }
        others.remove(node.getTitle());
        others.removeAll(prereqTitles);
        others.removeAll(childTitles);
        return new ArrayList<>(others);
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
