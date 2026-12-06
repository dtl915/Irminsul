package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Tests for {@link Topic}. */
class TopicTest {

    /** The topic's root. */
    private ConceptNode root;
    /** Sample node A. */
    private ConceptNode a;
    /** Sample node B. */
    private ConceptNode b;
    /** Sample node C. */
    private ConceptNode c;
    /** Sample node D. */
    private ConceptNode d;
    /** The topic under test. */
    private Topic topic;

    /** Builds root -> a, root -> b, b -> c, c -> d. */
    @BeforeEach
    void setUp() {
        root = new ConceptNode("Root");
        a = new ConceptNode("A");
        b = new ConceptNode("B");
        c = new ConceptNode("C");
        d = new ConceptNode("D");
        topic = new Topic("Topic", root);
        topic.addChild(root.getId(), a);
        topic.addChild(root.getId(), b);
        topic.addChild(b.getId(), c);
        topic.addChild(c.getId(), d);
    }

    private static Set<String> titles(List<ConceptNode> nodes) {
        return nodes.stream().map(ConceptNode::getTitle).collect(Collectors.toSet());
    }

    // ---------- construction ----------

    @Test
    void newTopicHasOnlyItsRoot() {
        Topic t = new Topic("T", root);

        assertEquals("T", t.getName());
        assertNotNull(t.getId());
        assertEquals(root.getId(), t.getRootNodeId());
        assertEquals(List.of(root), t.getNodes());
        assertTrue(t.getEdges().isEmpty());
    }

    @Test
    void newTopicsGetDifferentIds() {
        assertNotEquals(new Topic("T", root).getId(), new Topic("T", root).getId());
    }

    @Test
    void newTopicRejectsBadNameOrRoot() {
        assertThrows(IllegalArgumentException.class, () -> new Topic(null, root));
        assertThrows(IllegalArgumentException.class, () -> new Topic(" ", root));
        assertThrows(IllegalArgumentException.class, () -> new Topic("T", null));
    }

    @Test
    void rebuildsATopicFromItsParts() {
        Topic copy = new Topic(topic.getId(), topic.getName(), topic.getRootNodeId(),
                topic.getNodes(), topic.getEdges());

        assertEquals(topic.getId(), copy.getId());
        assertEquals(topic.getName(), copy.getName());
        assertEquals(topic.getRootNodeId(), copy.getRootNodeId());
        assertEquals(topic.getNodes(), copy.getNodes());
        assertEquals(topic.getEdges(), copy.getEdges());
    }

    @Test
    void rebuildRejectsMissingFields() {
        List<ConceptNode> nodes = List.of(root);
        List<Edge> edges = List.of();
        assertThrows(IllegalArgumentException.class, () -> new Topic(null, "T", root.getId(), nodes, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic(" ", "T", root.getId(), nodes, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic("i", null, root.getId(), nodes, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic("i", " ", root.getId(), nodes, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic("i", "T", null, nodes, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic("i", "T", " ", nodes, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic("i", "T", root.getId(), null, edges));
        assertThrows(IllegalArgumentException.class, () -> new Topic("i", "T", root.getId(), nodes, null));
    }

    @Test
    void rebuildRejectsDisconnectedGraph() {
        assertThrows(IllegalArgumentException.class,
                () -> new Topic("i", "T", root.getId(), List.of(root, a), List.of()));
    }

    // ---------- accessors ----------

    @Test
    void setNameRenames() {
        topic.setName("New");
        assertEquals("New", topic.getName());
    }

    @Test
    void getNodeReturnsNodeOrThrows() {
        assertSame(c, topic.getNode(c.getId()));
        assertThrows(IllegalArgumentException.class, () -> topic.getNode("nope"));
    }

    @Test
    void getNodesAndEdgesAreCopies() {
        topic.getNodes().clear();
        assertEquals(5, topic.getNodes().size());
        assertThrows(UnsupportedOperationException.class, () -> topic.getEdges().clear());
    }

    // ---------- adding ----------

    @Test
    void addChildAddsNodeAndEdge() {
        ConceptNode e = new ConceptNode("E");
        topic.addChild(a.getId(), e);

        assertSame(e, topic.getNode(e.getId()));
        assertTrue(topic.getEdges().contains(new Edge(a.getId(), e.getId())));
    }

    @Test
    void addChildRejectsUnknownParentOrExistingChild() {
        assertThrows(IllegalArgumentException.class, () -> topic.addChild("nope", new ConceptNode("E")));
        assertThrows(IllegalArgumentException.class, () -> topic.addChild(root.getId(), a));
    }

    @Test
    void addPrereqAddsNodeAndEdgeIntoTheNode() {
        ConceptNode p = new ConceptNode("P");
        topic.addPrereq(a.getId(), p);

        assertSame(p, topic.getNode(p.getId()));
        assertTrue(topic.getEdges().contains(new Edge(p.getId(), a.getId())));
    }

    @Test
    void addPrereqRejectsUnknownNodeOrExistingPrereq() {
        assertThrows(IllegalArgumentException.class, () -> topic.addPrereq("nope", new ConceptNode("P")));
        assertThrows(IllegalArgumentException.class, () -> topic.addPrereq(a.getId(), b));
    }

    // ---------- cycles and connectivity ----------

    @Test
    void isCyclicDetectsSelfAndReturningPaths() {
        assertTrue(topic.isCyclic(a.getId(), a.getId()));
        assertTrue(topic.isCyclic(d.getId(), root.getId()));   // d -> root closes root->b->c->d
        assertTrue(topic.isCyclic(d.getId(), b.getId()));
    }

    @Test
    void isCyclicIsFalseForForwardOrUnrelatedEdges() {
        assertFalse(topic.isCyclic(root.getId(), d.getId()));
        assertFalse(topic.isCyclic(a.getId(), b.getId()));
    }

    @Test
    void isCyclicComparesIdsByValue() {
        assertTrue(topic.isCyclic(new String(a.getId()), new String(a.getId())));
        assertTrue(topic.isCyclic(new String(d.getId()), new String(root.getId())));
    }

    @Test
    void isConnectedIgnoresEdgeDirection() {
        // a <- root -> b: reached from root in both directions of travel
        assertTrue(Topic.isConnected(a.getId(), topic.getNodes(), topic.getEdges()));
        assertTrue(Topic.isConnected(d.getId(), topic.getNodes(), topic.getEdges()));
    }

    @Test
    void isConnectedIsFalseWhenANodeIsUnreachable() {
        assertFalse(Topic.isConnected(root.getId(), List.of(root, a), List.of()));
    }

    // ---------- neighbours ----------

    @Test
    void getChildrenAndPrereqs() {
        assertEquals(Set.of("A", "B"), titles(topic.getChildren(root.getId())));
        assertEquals(Set.of("C"), titles(topic.getChildren(b.getId())));
        assertEquals(Set.of("B"), titles(topic.getPrereqs(c.getId())));
        assertTrue(topic.getPrereqs(root.getId()).isEmpty());
        assertTrue(topic.getChildren(d.getId()).isEmpty());
    }

    @Test
    void getChildrenAndPrereqsRejectUnknownNode() {
        assertThrows(IllegalArgumentException.class, () -> topic.getChildren("nope"));
        assertThrows(IllegalArgumentException.class, () -> topic.getPrereqs("nope"));
    }

    // ---------- deleting: the node and everything cut off from the root ----------

    @Test
    void deleteImpactOfALeafIsOnlyTheLeaf() {
        assertEquals(Set.of("A"), titles(topic.getDeleteNodeImpact(a.getId())));
        assertEquals(Set.of("D"), titles(topic.getDeleteNodeImpact(d.getId())));
    }

    @Test
    void deleteImpactIncludesTheWholeSubtreeCutOffFromTheRoot() {
        assertEquals(Set.of("B", "C", "D"), titles(topic.getDeleteNodeImpact(b.getId())));
        assertEquals(Set.of("C", "D"), titles(topic.getDeleteNodeImpact(c.getId())));
    }

    @Test
    void deleteImpactKeepsTheNodesTheRootStillReaches() {
        // Deleting c leaves root, a and b connected.
        assertFalse(titles(topic.getDeleteNodeImpact(c.getId())).contains("B"));
    }

    @Test
    void nodeWithAnotherPathToTheRootSurvives() {
        // Diamond: root -> a -> s and root -> b -> s
        ConceptNode s = new ConceptNode("S");
        Topic diamond = new Topic("diamond-id", "Diamond", root.getId(),
                List.of(root, a, b, s),
                List.of(new Edge(root.getId(), a.getId()), new Edge(root.getId(), b.getId()),
                        new Edge(a.getId(), s.getId()), new Edge(b.getId(), s.getId())));

        assertEquals(Set.of("A"), titles(diamond.getDeleteNodeImpact(a.getId())));
        diamond.removeNode(a.getId());
        assertEquals(Set.of("Root", "B", "S"), titles(diamond.getNodes()));
    }

    @Test
    void deleteImpactIgnoresEdgeDirection() {
        // p is a prerequisite of a: p -> a. Deleting b keeps it reachable via a.
        ConceptNode p = new ConceptNode("P");
        topic.addPrereq(a.getId(), p);

        assertEquals(Set.of("B", "C", "D"), titles(topic.getDeleteNodeImpact(b.getId())));
        assertEquals(Set.of("A", "P"), titles(topic.getDeleteNodeImpact(a.getId())));
    }

    @Test
    void deleteImpactRejectsRootAndUnknownNode() {
        assertThrows(IllegalArgumentException.class, () -> topic.getDeleteNodeImpact(root.getId()));
        assertThrows(IllegalArgumentException.class, () -> topic.getDeleteNodeImpact("nope"));
    }

    // ---------- removal ----------

    @Test
    void removeLeafRemovesOnlyTheLeafAndItsEdges() {
        topic.removeNode(a.getId());

        assertEquals(Set.of("Root", "B", "C", "D"), titles(topic.getNodes()));
        assertEquals(3, topic.getEdges().size());
        assertFalse(topic.getEdges().contains(new Edge(root.getId(), a.getId())));
    }

    @Test
    void removeNodeRemovesItsCutOffSubtree() {
        topic.removeNode(b.getId());

        assertEquals(Set.of("Root", "A"), titles(topic.getNodes()));
        assertEquals(List.of(new Edge(root.getId(), a.getId())), topic.getEdges());
        assertThrows(IllegalArgumentException.class, () -> topic.getNode(d.getId()));
    }

    @Test
    void removeNodeKeepsTheRootAndItsParentsSideIntact() {
        topic.removeNode(c.getId());

        assertEquals(Set.of("Root", "A", "B"), titles(topic.getNodes()));
        assertEquals(2, topic.getEdges().size());
    }

    @Test
    void removeRootThrowsAndChangesNothing() {
        assertThrows(IllegalArgumentException.class, () -> topic.removeNode(root.getId()));
        assertEquals(5, topic.getNodes().size());
        assertEquals(4, topic.getEdges().size());
    }

    @Test
    void removeUnknownNodeThrowsAndChangesNothing() {
        assertThrows(IllegalArgumentException.class, () -> topic.removeNode("nope"));
        assertEquals(5, topic.getNodes().size());
        assertEquals(4, topic.getEdges().size());
    }

    @Test
    void canRemoveSeveralNodesInARow() {
        topic.removeNode(a.getId());
        topic.removeNode(c.getId());

        assertEquals(Set.of("Root", "B"), titles(topic.getNodes()));
    }
}
