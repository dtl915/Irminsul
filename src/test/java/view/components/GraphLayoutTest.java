package view.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import use_case.share.EdgeDto;
import view.components.GraphLayout.Point;

class GraphLayoutTest {

    /** The width of every card. */
    private static final double WIDTH = 200;
    /** The distance between two rows. */
    private static final double ROW = 150;
    /** The least space between two cards. */
    private static final double GAP = 20;

    private static Map<String, Point> layout(List<String> ids, List<EdgeDto> edges) {
        return GraphLayout.layout(ids.get(0), ids, edges, id -> WIDTH, ROW, GAP).points();
    }

    private static EdgeDto edge(String from, String to) {
        return new EdgeDto(from, to);
    }

    @Test
    void aChainGoesDownOneRowPerStep() {
        Map<String, Point> points = layout(List.of("a", "b", "c"), List.of(edge("a", "b"), edge("b", "c")));

        assertEquals(0, points.get("a").row());
        assertEquals(1, points.get("b").row());
        assertEquals(2, points.get("c").row());
        assertEquals(2 * ROW, points.get("c").y());
    }

    @Test
    void prerequisitesSitJustAboveTheConceptTheyLeadTo() {
        // root -> n -> child, and p is a prerequisite of n only
        Map<String, Point> points = layout(List.of("root", "n", "child", "p"),
                List.of(edge("root", "n"), edge("n", "child"), edge("p", "n")));

        assertEquals(0, points.get("root").row());
        assertEquals(1, points.get("p").row());
        assertEquals(2, points.get("n").row());
        assertEquals(3, points.get("child").row());
    }

    @Test
    void aPrerequisiteSharesTheRowOfItsTargetsSiblings() {
        // frame 18: Neural Networks' prerequisites sit beside its siblings
        Map<String, Point> points = layout(List.of("root", "sibling", "n", "p"),
                List.of(edge("root", "sibling"), edge("root", "n"), edge("p", "n")));

        assertEquals(1, points.get("sibling").row());
        assertEquals(1, points.get("p").row());
        assertEquals(2, points.get("n").row());
    }

    @Test
    void theRootsPrerequisitesAreAboveIt() {
        Map<String, Point> points = layout(List.of("root", "p1", "p2", "c1"),
                List.of(edge("p1", "root"), edge("p2", "root"), edge("root", "c1")));

        assertEquals(0, points.get("p1").row());
        assertEquals(0, points.get("p2").row());
        assertEquals(1, points.get("root").row());
        assertEquals(2, points.get("c1").row());
    }

    @Test
    void cardsInARowDoNotOverlapAndKeepTheirOrder() {
        List<String> ids = List.of("root", "a", "b", "c", "d", "e");
        List<EdgeDto> edges = new ArrayList<>();
        for (String child : ids.subList(1, ids.size())) {
            edges.add(edge("root", child));
        }
        Map<String, Point> points = layout(ids, edges);

        List<Point> row = ids.subList(1, ids.size()).stream().map(points::get).toList();
        for (int i = 1; i < row.size(); i++) {
            assertTrue(row.get(i).x() - row.get(i - 1).x() >= WIDTH + GAP - 1e-9);
        }
        double middle = (row.get(0).x() + row.get(row.size() - 1).x()) / 2;
        assertEquals(points.get("root").x(), middle, 1e-6);
    }

    @Test
    void childrenGoUnderTheirOwnParent() {
        // two parents side by side, each with two children given in mixed order
        Map<String, Point> points = layout(List.of("root", "left", "right", "r1", "l1", "r2", "l2"),
                List.of(edge("root", "left"), edge("root", "right"), edge("left", "l1"), edge("left", "l2"),
                        edge("right", "r1"), edge("right", "r2")));

        List<String> bottom = List.of("r1", "l1", "r2", "l2").stream()
                .sorted(Comparator.comparingDouble(id -> points.get(id).x()))
                .toList();
        assertTrue(bottom.indexOf("l1") < bottom.indexOf("r1"));
        assertTrue(bottom.indexOf("l2") < bottom.indexOf("r1"));
        assertTrue(points.get("left").x() < points.get("right").x());
    }

    @Test
    void aWiderCardPushesItsNeighboursFurther() {
        Map<String, Point> points = GraphLayout.layout("a", List.of("a", "b"), List.of(),
                id -> id.equals("a") ? 400 : 200, ROW, GAP).points();

        assertEquals(300 + GAP, Math.abs(points.get("b").x() - points.get("a").x()), 1e-6);
    }

    @Test
    void anEdgeThatSkipsARowBendsBetweenTheCardsOfThatRow() {
        // root -> sibling, root -> n, p -> n: root -> n skips the row of sibling and p
        List<String> ids = List.of("root", "sibling", "n", "p");
        EdgeDto longEdge = edge("root", "n");
        GraphLayout.Result result = GraphLayout.layout("root", ids,
                List.of(edge("root", "sibling"), longEdge, edge("p", "n")), id -> WIDTH, ROW, GAP);

        List<Point> bends = result.bends().get(longEdge);
        assertEquals(1, bends.size());
        Point bend = bends.get(0);
        assertEquals(1, bend.row());
        for (String id : List.of("sibling", "p")) {
            assertTrue(Math.abs(result.points().get(id).x() - bend.x()) >= WIDTH / 2 + GAP - 1e-9);
        }
        assertTrue(result.bends().get(edge("root", "sibling")) == null);
    }

    @Test
    void aCycleStillGetsALayout() {
        Map<String, Point> points = layout(List.of("a", "b", "c"),
                List.of(edge("a", "b"), edge("b", "c"), edge("c", "b")));

        assertEquals(3, points.size());
        assertEquals(0, points.get("a").row());
    }

    @Test
    void edgesToUnknownConceptsAreIgnored() {
        Map<String, Point> points = layout(List.of("a"), List.of(edge("a", "gone"), edge("gone", "a")));

        assertEquals(0, points.get("a").row());
        assertEquals(0, points.get("a").x(), 1e-9);
    }
}
