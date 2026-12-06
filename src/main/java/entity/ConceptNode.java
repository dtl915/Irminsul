package entity;

import java.util.UUID;

/**
 * A single concept in a topic's graph, with its title, overview, how far the user has got
 * with it, and whether it has already been expanded into child concepts.
 */
public class ConceptNode {
    /** How far the user has got with a concept. */
    public enum States {
        /** The user has not opened the concept. */
        UNVISITED,
        /** The user has opened the concept but not mastered it. */
        VISITED,
        /** The user has marked the concept as mastered. */
        MASTERED
    }

    /** The node's id, unique within the application. */
    private final String id;
    /** The concept's name, as shown on its card. */
    private String title;
    /** The concept's Markdown overview, or null before it is expanded. */
    private String overview;
    /** How far the user has got with the concept. */
    private States state;
    /** Whether the concept's neighbours have been generated. */
    private boolean expanded;

    /**
     * Creates a new unvisited, unexpanded node with a random id and an empty overview.
     *
     * @param title the concept's title
     */
    public ConceptNode(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title of the node is empty");
        }
        this.id = UUID.randomUUID().toString();
        this.title = title.trim();
        this.overview = "";
        this.state = States.UNVISITED;
        this.expanded = false;
    }

    /**
     * Recreates an existing node.
     *
     * @param id       the node's id
     * @param title    the concept's title
     * @param overview the concept's overview, in markdown
     * @param state    the node's mastery state
     * @param expanded whether the node has already been expanded
     * @throws IllegalArgumentException if the id or title is null or blank
     */
    public ConceptNode(String id, String title, String overview, States state, boolean expanded) {
        if (id == null || title == null || id.isBlank() || title.isBlank()) {
            throw new IllegalArgumentException("id or title of the node is empty");
        }
        this.id = id;
        this.title = title.trim();
        this.overview = overview;
        this.state = state;
        this.expanded = expanded;
    }

    /**
     * Returns the node's id.
     *
     * @return the id
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the concept's title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Renames the concept.
     *
     * @param title the new title
     * @throws IllegalArgumentException if the title is null or blank
     */
    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title is empty");
        }
        this.title = title.trim();
    }

    /**
     * Returns the concept's overview.
     *
     * @return the overview, in markdown
     */
    public String getOverview() {
        return overview;
    }

    /**
     * Replaces the concept's overview.
     *
     * @param overview the new overview
     * @throws IllegalArgumentException if the overview is null or blank
     */
    public void setOverview(String overview) {
        if (overview == null || overview.isBlank()) {
            throw new IllegalArgumentException("overview is empty");
        }
        this.overview = overview;
    }

    /**
     * Returns how far the user has got with the concept.
     *
     * @return the mastery state
     */
    public States getState() {
        return state;
    }

    /**
     * Sets the mastery state directly, e.g. to restore an earlier one.
     *
     * @param state the new state
     */
    public void setState(States state) {
        this.state = state;
    }

    /**
     * Marks the node as visited, even if it was mastered.
     */
    public void markVisited() {
        state = States.VISITED;
    }

    /**
     * Marks the node as mastered.
     */
    public void markMastered() {
        state = States.MASTERED;
    }

    /**
     * Whether the node has already been expanded.
     *
     * @return true if it has
     */
    public boolean isExpanded() {
        return expanded;
    }

    /**
     * Marks the node as expanded.
     */
    public void markExpanded() {
        this.expanded = true;
    }

}
