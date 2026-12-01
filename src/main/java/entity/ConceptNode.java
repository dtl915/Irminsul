package entity;

import java.util.UUID;

/** A single concept in a topic's graph. */
public class ConceptNode {
    /** How far the user has got with a concept. */
    public enum States {
        UNVISITED, VISITED, MASTERED
    }

    private final String id;
    private String title;
    private String overview;
    private States state;
    private boolean expanded;

    public ConceptNode(String title) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.overview = "";
        this.state = States.UNVISITED;
        this.expanded = false;
    }

    public ConceptNode(String id, String title, String overview, States state, boolean expanded) {
        if (id == null || title == null || id.isBlank() || title.isBlank()) {
            throw new IllegalArgumentException("id or title of the node is empty");
        }
        this.id = id;
        this.title = title;
        this.overview = overview;
        this.state = state;
        this.expanded = expanded;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title is empty");
        }
        this.title = title;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        if (overview == null || overview.isBlank()) {
            throw new IllegalArgumentException("overview is empty");
        }
        this.overview = overview;
    }

    public States getState() {
        return state;
    }

    public void setState(States state) {
        this.state = state;
    }

    public void markVisited() {
        state = States.VISITED;
    }

    public void markMastered() {
        state = States.MASTERED;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void markExpanded() {
        this.expanded = true;
    }

}
