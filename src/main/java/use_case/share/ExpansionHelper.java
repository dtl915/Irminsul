package use_case.share;

import java.util.ArrayList;
import java.util.List;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;

/**
 * Steps shared by the use cases that expand a node with the LLM: UC-1
 * (expanding the root of a new topic) and UC-2 (expanding any other node).
 * Each interactor still makes the first request itself, because what it
 * presents on failure differs.
 */
public final class ExpansionHelper {

    /** The most prerequisites or children the LLM should return (C10). */
    public static final int MAX_NEIGHBOURS = 5;

    /** Not instantiated: every method is static. */
    private ExpansionHelper() {
    }

    /**
     * The nodes an expansion added to a topic.
     *
     * @param prereqs  the new prerequisite nodes, now parents of the expanded node
     * @param children the new child nodes of the expanded node
     */
    public record AddedNodes(List<ConceptNode> prereqs, List<ConceptNode> children) {
    }

    /**
     * Tells whether the LLM returned an expansion with an overview. An
     * expansion without one counts as a failed request (malformed or empty
     * content, N6).
     *
     * @param expansion the LLM's result, possibly null
     * @return true if it has a non-blank overview
     */
    public static boolean hasOverview(ExpansionResult expansion) {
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
     * @param expansion the LLM's result
     * @return true if either list is longer than {@value #MAX_NEIGHBOURS}
     */
    public static boolean isTooLong(ExpansionResult expansion) {
        int prereqCount = titlesOf(expansion.prereqs()).size();
        int childCount = titlesOf(expansion.children()).size();
        return prereqCount > MAX_NEIGHBOURS || childCount > MAX_NEIGHBOURS;
    }

    /**
     * Asks the LLM once for an expansion with at most {@value #MAX_NEIGHBOURS}
     * prerequisites and children (C10). The revised result is accepted as
     * is, even if it is still too long. If the second request fails or
     * returns no overview, the first expansion is used instead.
     *
     * @param llm     the LLM to ask
     * @param context what the LLM was told about the node
     * @param tooLong the first expansion, which had too many nodes
     * @return the expansion to use
     */
    public static ExpansionResult requestShorter(LLMGateway llm, ConceptContext context,
            ExpansionResult tooLong) {
        ExpansionResult revised;
        try {
            revised = llm.reExpand(context, tooLong);
        } catch (LLMException | MissingSettingsException e) {
            return tooLong;
        }

        if (!hasOverview(revised)) {
            return tooLong;
        }
        return revised;
    }

    /**
     * Stores the overview on the node and adds one new unvisited node per
     * prerequisite title (as a parent of the node) and per child title (as a
     * child of the node). Blank titles are skipped. With no prerequisites
     * and no children, only the overview is stored. The node's progress
     * state and expanded flag are left to the caller.
     *
     * @param topic     the topic the node belongs to
     * @param node      the node being expanded
     * @param expansion the LLM's result
     * @return the nodes that were added
     */
    public static AddedNodes addExpansion(Topic topic, ConceptNode node, ExpansionResult expansion) {
        node.setOverview(expansion.overview());
        String nodeId = node.getId();

        List<String> prereqTitles = titlesOf(expansion.prereqs());
        List<String> childTitles = titlesOf(expansion.children());
        List<ConceptNode> prereqs = new ArrayList<>();
        List<ConceptNode> children = new ArrayList<>();

        for (String prereqTitle : prereqTitles) {
            ConceptNode prereq = new ConceptNode(prereqTitle);
            topic.addPrereq(nodeId, prereq);
            prereqs.add(prereq);
        }
        for (String childTitle : childTitles) {
            ConceptNode child = new ConceptNode(childTitle);
            topic.addChild(nodeId, child);
            children.add(child);
        }
        return new AddedNodes(List.copyOf(prereqs), List.copyOf(children));
    }

    /**
     * Cleans up a list of titles from the LLM: drops null and blank titles
     * and strips the rest.
     *
     * @param titles the titles, possibly null
     * @return the usable titles, in the same order
     */
    private static List<String> titlesOf(List<String> titles) {
        if (titles == null) {
            return List.of();
        }
        List<String> usable = new ArrayList<>();
        for (String title : titles) {
            if (title != null && !title.isBlank()) {
                usable.add(title.strip());
            }
        }
        return usable;
    }
}
