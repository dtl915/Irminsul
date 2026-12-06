package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/** Tests for {@link Edge}. */
class EdgeTest {

    @Test
    void holdsValues() {
        Edge e = new Edge("a", "b");
        assertEquals("a", e.fromNodeId());
        assertEquals("b", e.toNodeId());
    }

    @Test
    void equalEndpointsGiveEqualEdges() {
        assertEquals(new Edge("a", "b"), new Edge("a", "b"));
        assertNotEquals(new Edge("a", "b"), new Edge("b", "a"));
    }

    @Test
    void rejectsNullOrBlankFrom() {
        assertThrows(IllegalArgumentException.class, () -> new Edge(null, "b"));
        assertThrows(IllegalArgumentException.class, () -> new Edge(" ", "b"));
    }

    @Test
    void rejectsNullOrBlankTo() {
        assertThrows(IllegalArgumentException.class, () -> new Edge("a", null));
        assertThrows(IllegalArgumentException.class, () -> new Edge("a", " "));
    }

    @Test
    void rejectsSelfLoop() {
        assertThrows(IllegalArgumentException.class, () -> new Edge("a", "a"));
        // equal but distinct string instances are still a self-loop
        assertThrows(IllegalArgumentException.class, () -> new Edge(new String("a"), new String("a")));
    }
}
