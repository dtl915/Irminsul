package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import entity.ConceptNode.States;

/** Tests for {@link ConceptNode}. */
class ConceptNodeTest {

    @Test
    void newNodeIsUnvisitedAndUnexpanded() {
        ConceptNode node = new ConceptNode("Groups");

        assertEquals(States.UNVISITED, node.getState());
        assertFalse(node.isExpanded());
        assertEquals("", node.getOverview());
        assertNotNull(node.getId());
    }

    @Test
    void markMasteredAndVisitedChangeState() {
        ConceptNode node = new ConceptNode("Groups");

        node.markMastered();
        assertEquals(States.MASTERED, node.getState());
        node.markVisited();
        assertEquals(States.VISITED, node.getState());
    }

    @Test
    void setStateReplacesState() {
        ConceptNode node = new ConceptNode("Groups");
        node.setState(States.MASTERED);
        assertEquals(States.MASTERED, node.getState());
    }

    @Test
    void markExpandedSetsFlag() {
        ConceptNode node = new ConceptNode("Groups");
        node.markExpanded();
        assertTrue(node.isExpanded());
    }

    @Test
    void fullConstructorKeepsFields() {
        ConceptNode node = new ConceptNode("i", "t", "o", States.VISITED, true);

        assertEquals("i", node.getId());
        assertEquals("t", node.getTitle());
        assertEquals("o", node.getOverview());
        assertEquals(States.VISITED, node.getState());
        assertTrue(node.isExpanded());
    }

    @Test
    void fullConstructorRejectsBlankOrNullIdAndTitle() {
        assertThrows(IllegalArgumentException.class, () -> new ConceptNode(null, "t", "o", States.VISITED, false));
        assertThrows(IllegalArgumentException.class, () -> new ConceptNode(" ", "t", "o", States.VISITED, false));
        assertThrows(IllegalArgumentException.class, () -> new ConceptNode("i", null, "o", States.VISITED, false));
        assertThrows(IllegalArgumentException.class, () -> new ConceptNode("i", " ", "o", States.VISITED, false));
    }

    @Test
    void setTitleRenamesAndRejectsBlank() {
        ConceptNode node = new ConceptNode("Groups");
        node.setTitle("Rings");
        assertEquals("Rings", node.getTitle());
        assertThrows(IllegalArgumentException.class, () -> node.setTitle(null));
        assertThrows(IllegalArgumentException.class, () -> node.setTitle("  "));
    }

    @Test
    void setOverviewReplacesAndRejectsBlank() {
        ConceptNode node = new ConceptNode("Groups");
        node.setOverview("A set with an operation.");
        assertEquals("A set with an operation.", node.getOverview());
        assertThrows(IllegalArgumentException.class, () -> node.setOverview(null));
        assertThrows(IllegalArgumentException.class, () -> node.setOverview(" "));
    }
}
