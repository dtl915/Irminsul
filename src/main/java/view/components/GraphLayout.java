package view.components;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import use_case.share.EdgeDto;

/**
 * Places the concepts of a graph in rows, top to bottom, so that every edge
 * points down: a concept sits below everything it builds on. It has no
 * JavaFX state, so it can be tested on its own.
 *
 * <ol>
 * <li>Rows: each concept goes one row below the lowest concept it builds on
 * (longest path). A prerequisite (a concept, other than the root, that builds
 * on nothing) goes below the other concepts that the concept it leads to
 * builds on, so it sits between that concept and its parent, as in the
 * storyboard. Then each prerequisite is pulled down to sit just above the
 * highest concept it leads to.</li>
 * <li>Long edges: an edge that skips rows gets a narrow placeholder in
 * each row it crosses, so the cards of those rows make room for it and the
 * edge can be drawn between them through its bend points.</li>
 * <li>Order within a row: a few sweeps down and up the rows sort each row by
 * the mean position of its neighbours in the row before (or after), so
 * that edges cross less.</li>
 * <li>Positions: each concept is placed under the mean of the concepts it
 * builds on (a concept with none, over the mean of those it leads to),
 * then pushed apart so the cards of a row don't overlap.</li>
 * </ol>
 * Concepts keep their given order when nothing else decides. A cycle, which
 * a topic shouldn't have, still gets a layout: its concepts go in the first
 * row it can reach.
 */
public final class GraphLayout {

    /** Number of down-and-up ordering sweeps. */
    private static final int ORDER_SWEEPS = 4;
    /** Number of down-and-up positioning passes. */
    private static final int POSITION_PASSES = 3;
    /** The width kept free in a row for an edge crossing it, in pixels. */
    private static final double EDGE_WIDTH = 8;

    /**
     * The centre of a concept's card.
     *
     * @param x   the horizontal centre, in pixels; the graph is centred on 0
     * @param y   the vertical centre, in pixels; the first row is at 0
     * @param row the row, counted from 0 at the top
     */
    public record Point(double x, double y, int row) {
    }

    /**
     * A finished layout.
     *
     * @param points the centre of each concept's card, by id
     * @param bends  for each edge that skips rows, where it crosses each row
     *               between its ends, from top to bottom; other edges have none
     */
    public record Result(Map<String, Point> points, Map<EdgeDto, List<Point>> bends) {
    }

    /** Each node's prerequisites, by id. */
    private final Map<String, List<String>> predecessors = new LinkedHashMap<>();
    /** Each node's dependents, by id. */
    private final Map<String, List<String>> successors = new LinkedHashMap<>();
    /** The predecessors that decide the rows: the real ones, plus those given to prerequisites. */
    private final Map<String, List<String>> rowPredecessors = new LinkedHashMap<>();
    /** The edges between rows: each node's dependents on the next row down. */
    private final Map<String, List<String>> rowSuccessors = new LinkedHashMap<>();
    /** The edges as drawn: long edges go through placeholders, which these maps include. */
    private final Map<String, List<String>> chainPredecessors = new LinkedHashMap<>();
    /** The edges as drawn, through placeholders, from each node or placeholder to the next. */
    private final Map<String, List<String>> chainSuccessors = new LinkedHashMap<>();
    /** The placeholders each long edge goes through, top to bottom. */
    private final Map<EdgeDto, List<String>> placeholders = new LinkedHashMap<>();
    /** The edges, as given. */
    private final List<EdgeDto> edges = new ArrayList<>();
    /** The id of the root. */
    private final String rootId;
    /** Gives each node's width. */
    private final ToDoubleFunction<String> widthOf;
    /** The least space between two cards in a row. */
    private final double gap;
    /** The row of each node and placeholder. */
    private final Map<String, Integer> rowOf = new HashMap<>();
    /** The x coordinate of the centre of each node and placeholder. */
    private final Map<String, Double> xOf = new HashMap<>();
    /** The ids on each row, left to right. */
    private final List<List<String>> rows = new ArrayList<>();

    private GraphLayout(String rootId, List<String> nodeIds, List<EdgeDto> edges, ToDoubleFunction<String> widthOf,
            double gap) {
        this.rootId = rootId;
        this.widthOf = widthOf;
        this.gap = gap;
        for (String id : nodeIds) {
            predecessors.put(id, new ArrayList<>());
            successors.put(id, new ArrayList<>());
        }
        for (EdgeDto edge : edges) {
            String from = edge.fromNodeId();
            String to = edge.toNodeId();
            if (predecessors.containsKey(from) && predecessors.containsKey(to) && !from.equals(to)
                    && !successors.get(from).contains(to)) {
                successors.get(from).add(to);
                predecessors.get(to).add(from);
                this.edges.add(edge);
            }
        }
    }

    /**
     * Lays out a graph.
     *
     * @param rootId    the root concept's id: the one concept that builds on
     *                  nothing without being a prerequisite
     * @param nodeIds   the concepts' ids, in the order to keep when nothing else decides
     * @param edges     the edges; an edge whose ends aren't both listed is ignored
     * @param widthOf   gives each concept's card width, in pixels
     * @param rowHeight the distance between the centres of two rows, in pixels
     * @param gap       the least space between two cards in a row, in pixels
     * @return the centre of each concept's card, and the bend points of the
     *         edges that skip rows
     */
    public static Result layout(String rootId, List<String> nodeIds, List<EdgeDto> edges,
            ToDoubleFunction<String> widthOf, double rowHeight, double gap) {
        GraphLayout layout = new GraphLayout(rootId, nodeIds, edges, widthOf, gap);
        layout.assignRows();
        layout.addPlaceholders();
        layout.orderRows();
        layout.position();
        Map<String, Point> points = new LinkedHashMap<>();
        for (String id : layout.predecessors.keySet()) {
            points.put(id, layout.point(id, rowHeight));
        }
        Map<EdgeDto, List<Point>> bends = new LinkedHashMap<>();
        layout.placeholders.forEach((edge, ids) -> bends.put(edge,
                ids.stream().map(id -> layout.point(id, rowHeight)).toList()));
        return new Result(points, bends);
    }

    /**
     * Builds a node's position from its row and horizontal placement.
     *
     * @param id        the node's id
     * @param rowHeight the vertical distance between rows
     * @return the node's position
     */
    private Point point(String id, double rowHeight) {
        int row = rowOf.get(id);
        return new Point(xOf.get(id), row * rowHeight, row);
    }

    /** Step 1: puts every concept in a row. */
    private void assignRows() {
        addRowPredecessors();
        List<String> order = topologicalOrder();
        for (String id : order) {
            int row = 0;
            for (String pred : rowPredecessors.get(id)) {
                if (rowOf.containsKey(pred)) {
                    row = Math.max(row, rowOf.get(pred) + 1);
                }
            }
            rowOf.put(id, row);
        }
        for (int i = order.size() - 1; i >= 0; i--) {
            String id = order.get(i);
            if (!isPrerequisite(id)) {
                continue;
            }
            int highest = successors.get(id).stream().mapToInt(rowOf::get).min().orElseThrow();
            if (highest - 1 > rowOf.get(id)) {
                rowOf.put(id, highest - 1);
            }
        }
        int last = rowOf.values().stream().mapToInt(Integer::intValue).max().orElse(-1);
        for (int row = 0; row <= last; row++) {
            rows.add(new ArrayList<>());
        }
        for (String id : predecessors.keySet()) {
            rows.get(rowOf.get(id)).add(id);
        }
    }

    /**
     * Step 1b: gives each edge that skips rows a placeholder in every row it
     * crosses, chained from one end to the other.
     */
    private void addPlaceholders() {
        for (String id : predecessors.keySet()) {
            chainPredecessors.put(id, new ArrayList<>(predecessors.get(id)));
            chainSuccessors.put(id, new ArrayList<>(successors.get(id)));
        }
        for (EdgeDto edge : edges) {
            String from = edge.fromNodeId();
            String to = edge.toNodeId();
            int first = rowOf.get(from) + 1;
            int last = rowOf.get(to) - 1;
            if (first > last) {
                continue;
            }
            chainSuccessors.get(from).remove(to);
            chainPredecessors.get(to).remove(from);
            List<String> chain = new ArrayList<>();
            String previous = from;
            for (int row = first; row <= last; row++) {
                String id = "\u0000edge" + placeholders.size() + ":" + row;
                chain.add(id);
                rowOf.put(id, row);
                rows.get(row).add(id);
                chainPredecessors.put(id, new ArrayList<>(List.of(previous)));
                chainSuccessors.put(id, new ArrayList<>());
                chainSuccessors.get(previous).add(id);
                previous = id;
            }
            chainSuccessors.get(previous).add(to);
            chainPredecessors.get(to).add(previous);
            placeholders.put(edge, chain);
        }
    }

    /**
     * Fills the row predecessors: each concept's real predecessors, and for a
     * prerequisite, also the concepts that the concepts it leads to build on
     * (except other prerequisites, and any it leads to itself, which would
     * make a cycle).
     */
    private void addRowPredecessors() {
        for (String id : predecessors.keySet()) {
            rowPredecessors.put(id, new ArrayList<>(predecessors.get(id)));
            rowSuccessors.put(id, new ArrayList<>(successors.get(id)));
        }
        for (String prereq : predecessors.keySet()) {
            if (!isPrerequisite(prereq)) {
                continue;
            }
            Set<String> reachable = reachableFrom(prereq);
            for (String target : successors.get(prereq)) {
                for (String parent : predecessors.get(target)) {
                    if (!isPrerequisite(parent) && !reachable.contains(parent)
                            && !rowPredecessors.get(prereq).contains(parent)) {
                        rowPredecessors.get(prereq).add(parent);
                        rowSuccessors.get(parent).add(prereq);
                    }
                }
            }
        }
    }

    /**
     * Tells whether a node is a starting prerequisite: not the root, with no
     * predecessors, and with something that builds on it.
     *
     * @param id the node's id
     * @return true if it is
     */
    private boolean isPrerequisite(String id) {
        return !id.equals(rootId) && predecessors.get(id).isEmpty() && !successors.get(id).isEmpty();
    }

    /**
     * Finds every node that can be reached from a node by following edges forward.
     *
     * @param start the node to start at, which is not included unless a cycle leads back
     * @return the reachable nodes
     */
    private Set<String> reachableFrom(String start) {
        Set<String> seen = new LinkedHashSet<>();
        Deque<String> todo = new ArrayDeque<>(List.of(start));
        while (!todo.isEmpty()) {
            for (String next : successors.get(todo.poll())) {
                if (seen.add(next)) {
                    todo.add(next);
                }
            }
        }
        return seen;
    }

    /**
     * Orders the concepts so each comes after everything it builds on (Kahn's
     * algorithm, keeping the given order among equals). Concepts on a cycle
     * come last, in the given order.
     *
     * @return the concepts' ids
     */
    private List<String> topologicalOrder() {
        Map<String, Integer> waiting = new HashMap<>();
        Deque<String> ready = new ArrayDeque<>();
        for (String id : rowPredecessors.keySet()) {
            waiting.put(id, rowPredecessors.get(id).size());
            if (rowPredecessors.get(id).isEmpty()) {
                ready.add(id);
            }
        }
        Set<String> order = new LinkedHashSet<>();
        while (!ready.isEmpty()) {
            String id = ready.poll();
            order.add(id);
            for (String next : rowSuccessors.get(id)) {
                int left = waiting.merge(next, -1, Integer::sum);
                if (left == 0) {
                    ready.add(next);
                }
            }
        }
        order.addAll(predecessors.keySet());
        return new ArrayList<>(order);
    }

    /** Step 2: sorts each row by its neighbours' mean position, sweeping down then up. */
    private void orderRows() {
        for (int sweep = 0; sweep < ORDER_SWEEPS; sweep++) {
            for (int row = 1; row < rows.size(); row++) {
                sortByNeighbours(rows.get(row), chainPredecessors);
            }
            for (int row = rows.size() - 2; row >= 0; row--) {
                sortByNeighbours(rows.get(row), chainSuccessors);
            }
        }
    }

    /**
     * Orders a row by the average position of each node's neighbours in the
     * adjacent row, to reduce crossing edges. A node without neighbours keeps its
     * current position.
     *
     * @param row        the row to sort, changed in place
     * @param neighbours each node's neighbours in the adjacent row
     */
    private void sortByNeighbours(List<String> row, Map<String, List<String>> neighbours) {
        Map<String, Double> key = new HashMap<>();
        for (String id : row) {
            List<String> around = neighbours.get(id);
            double own = rank(id);
            key.put(id, around.isEmpty() ? own : around.stream().mapToDouble(this::rank).average().orElse(own));
        }
        row.sort(Comparator.comparingDouble(key::get));
    }

    /**
     * Returns a concept's place in its row, centred on 0 so that rows of
     * different lengths line up.
     *
     * @param id the concept's id
     * @return its index minus the row's middle index
     */
    private double rank(String id) {
        List<String> row = rows.get(rowOf.get(id));
        return row.indexOf(id) - (row.size() - 1) / 2.0;
    }

    /** Step 3: gives every concept its horizontal position. */
    private void position() {
        for (List<String> row : rows) {
            List<Double> start = new ArrayList<>();
            for (int i = 0; i < row.size(); i++) {
                start.add(0.0);
            }
            place(row, start);
        }
        for (int pass = 0; pass < POSITION_PASSES; pass++) {
            for (List<String> row : rows) {
                place(row, desired(row, chainPredecessors, true));
            }
            for (int r = rows.size() - 1; r >= 0; r--) {
                List<String> row = rows.get(r);
                place(row, desired(row, chainSuccessors, false));
            }
        }
    }

    /**
     * Returns where each concept of a row would like to be: over or under the
     * mean of its neighbours, or where it is now.
     *
     * @param row        the row
     * @param neighbours the neighbours to follow
     * @param always     true to follow them whenever there are any; false to
     *                   follow them only for a concept that builds on nothing
     * @return the wanted centres, in the row's order
     */
    private List<Double> desired(List<String> row, Map<String, List<String>> neighbours, boolean always) {
        List<Double> wanted = new ArrayList<>();
        for (String id : row) {
            List<String> around = neighbours.get(id);
            boolean follow = !around.isEmpty() && (always || chainPredecessors.get(id).isEmpty());
            wanted.add(follow ? around.stream().mapToDouble(xOf::get).average().orElseThrow() : xOf.get(id));
        }
        return wanted;
    }

    /**
     * Places a row's cards as near their wanted centres as the order and the
     * gap allow: pushes each card right of the one before it, then shifts the
     * row so that, on average, the cards sit where they wanted.
     *
     * @param row    the row
     * @param wanted the wanted centres, in the row's order
     */
    private void place(List<String> row, List<Double> wanted) {
        double[] x = new double[row.size()];
        double shift = 0;
        for (int i = 0; i < row.size(); i++) {
            x[i] = wanted.get(i);
            if (i > 0) {
                double least = x[i - 1] + (width(row.get(i - 1)) + width(row.get(i))) / 2 + gap;
                x[i] = Math.max(x[i], least);
            }
            shift += wanted.get(i) - x[i];
        }
        shift = row.isEmpty() ? 0 : shift / row.size();
        for (int i = 0; i < row.size(); i++) {
            xOf.put(row.get(i), x[i] + shift);
        }
    }

    /**
     * Returns a node's width, or the small width kept free for an edge passing through the row.
     *
     * @param id the node's id
     * @return the width
     */
    private double width(String id) {
        return predecessors.containsKey(id) ? widthOf.applyAsDouble(id) : EDGE_WIDTH;
    }
}
