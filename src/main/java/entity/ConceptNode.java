package entity;

/** A single concept in a topic's graph. */
public class ConceptNode {
    /** How far the user has got with a concept. */
    public enum States {
        UNVISITED, VISITED, MASTERED
    }
}
