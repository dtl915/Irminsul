package view.components;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * The storyboard's icons, drawn as outlined shapes on a 24×24 grid so no icon
 * library is needed. The outline shapes follow the Lucide icon set (ISC
 * licence). An icon takes its colour from CSS: style class {@code icon}, and
 * {@code -fx-stroke} sets the colour.
 */
public final class Icons {

    /** The icons available. */
    public enum Shape {
        /** A plus sign, for "New Topic". */
        PLUS("M5 12h14M12 5v14"),
        /** A cross, for closing banners and dialogs. */
        CLOSE("M18 6 6 18M6 6l12 12"),
        /** An arrow pointing left, for going back. */
        BACK("M12 19l-7-7 7-7M19 12H5"),
        /** A paper plane, for sending. */
        SEND("M22 2 11 13M22 2l-7 20-4-9-9-4z"),
        /** A speech bubble, for inputs that ask or create. */
        CHAT("M7.9 20A9 9 0 1 0 4 16.1L2 22z"),
        /** A circle with an exclamation mark, for errors. */
        ALERT("M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0M12 8v4M12 16h.01"),
        /** A circle with a tick, for success. */
        CHECK("M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0M9 12l2 2 4-4"),
        /** A triangle with an exclamation mark, for warnings. */
        WARNING("M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"
                + "M12 9v4M12 17h.01"),
        /** A person, for the user's messages. */
        USER("M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2M8 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0"),
        /** A minus sign, for zooming out. */
        MINUS("M5 12h14"),
        /** Four corners, for fitting the graph to the window. */
        FIT("M8 3H5a2 2 0 0 0-2 2v3M21 8V5a2 2 0 0 0-2-2h-3M3 16v3a2 2 0 0 0 2 2h3M16 21h3a2 2 0 0 0 2-2v-3"),
        /** Two circling arrows, for regenerating. */
        REFRESH("M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8M21 3v5h-5M21 12a9 9 0 0 1-9 9"
                + " 9.75 9.75 0 0 1-6.74-2.74L3 16M8 16H3v5"),
        /** A pencil, for renaming. */
        PENCIL("M21.17 6.81a1 1 0 0 0-3.99-3.99L3.84 16.17a2 2 0 0 0-.5.83l-1.32 4.35a.5.5 0 0 0 .62.62"
                + "l4.35-1.32a2 2 0 0 0 .83-.5zM15 5l4 4"),
        /** An arrow turning down and right, for adding a child concept. */
        CHILD("M15 10l5 5-5 5M4 4v7a4 4 0 0 0 4 4h12"),
        /** A bin, for deleting. */
        TRASH("M3 6h18M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2M10 11v6M14 11v6"),
        /** Three dots, for a menu of more actions. */
        MORE("M5 12h.01M12 12h.01M19 12h.01"),
        /** A page, for a saved topic. */
        FILE("M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8zM14 2v6h6M16 13H8M16 17H8M10 9H8"),
        /** A cog, for settings. */
        GEAR("M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08"
                + "a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51"
                + "a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08"
                + "a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18"
                + "a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39"
                + "a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09"
                + "a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25"
                + "a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2zM9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0");

        /** The SVG path of the icon, on the 24×24 grid. */
        private final String path;

        Shape(String path) {
            this.path = path;
        }
    }

    /** The logo's branches, on the 24×24 grid. */
    private static final String LOGO_BRANCHES = "M12 20.5V9.5M12 13.5 7 8.5M12 13.5l5-5M8.5 20.5h7";
    /** The logo's outer nodes, left to right, as {x, y, radius} on the grid. */
    private static final double[][] LOGO_NODES = {{6.5, 7.5, 2}, {12, 6.5, 2}, {17.5, 7.5, 2}};
    /** The logo's two lighter inner nodes, as {x, y, radius} on the grid. */
    private static final double[][] LOGO_INNER_NODES = {{8.8, 11, 1.3}, {15.2, 11, 1.3}};
    /** The width and height of the grid every icon is drawn on. */
    private static final double GRID_SIZE = 24;
    /** The centre of the grid, on both axes. */
    private static final double GRID_CENTRE = GRID_SIZE / 2;
    /** The stroke width of the logo's branches and the Mastered tick. */
    private static final double BOLD_STROKE = 2.2;
    /** The radius of the ring of a state icon. */
    private static final double STATE_RING_RADIUS = 9;
    /** The radius of the Visited icon's half-fill. */
    private static final double VISITED_FILL_RADIUS = 6.5;
    /** The Visited half-fill starts at the top of the circle and covers its left half. */
    private static final double VISITED_START_ANGLE = 90;
    /** How far the Visited half-fill goes round, in degrees. */
    private static final double VISITED_EXTENT = 180;

    private Icons() {
    }

    /**
     * Creates an outlined icon.
     *
     * @param shape the icon to draw
     * @param size  its width and height, in pixels
     * @return the icon, with style class {@code icon}
     */
    public static Node icon(Shape shape, double size) {
        SVGPath path = new SVGPath();
        path.setContent(shape.path);
        path.getStyleClass().add("icon");
        path.setStrokeWidth(2);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return scaled(path, size);
    }

    /**
     * Creates the Irminsul logo: a small tree whose branches end in nodes.
     *
     * @param size its width and height, in pixels
     * @return the logo, with style class {@code logo}
     */
    public static Node logo(double size) {
        SVGPath branches = new SVGPath();
        branches.setContent(LOGO_BRANCHES);
        branches.getStyleClass().add("logo-branches");
        branches.setStrokeWidth(BOLD_STROKE);
        branches.setStrokeLineCap(StrokeLineCap.ROUND);
        branches.setStrokeLineJoin(StrokeLineJoin.ROUND);

        Group drawing = new Group(branches);
        for (double[] outer : LOGO_NODES) {
            drawing.getChildren().add(node(outer, "logo-node"));
        }
        for (double[] inner : LOGO_INNER_NODES) {
            drawing.getChildren().add(node(inner, "logo-node-light"));
        }
        drawing.getStyleClass().add("logo");
        return scaled(drawing, size);
    }

    /**
     * Creates the icon of a concept's learning state: an empty circle for
     * Unvisited, a half-filled circle for Visited, a green tick for Mastered.
     *
     * @param state the state's name: "UNVISITED", "VISITED" or "MASTERED"
     * @param size  its width and height, in pixels
     * @return the icon, with style class {@code state-icon} and one of
     *         {@code state-unvisited}, {@code state-visited}, {@code state-mastered}
     */
    public static Node state(String state, double size) {
        Circle ring = new Circle(GRID_CENTRE, GRID_CENTRE, STATE_RING_RADIUS);
        ring.getStyleClass().add("state-ring");
        ring.setStrokeWidth(2);
        Group drawing = new Group(ring);
        String styleClass;
        if ("MASTERED".equals(state)) {
            styleClass = "state-mastered";
            SVGPath tick = new SVGPath();
            tick.setContent("M8 12.5l2.8 2.8L16.2 9.6");
            tick.getStyleClass().add("state-tick");
            tick.setStrokeWidth(BOLD_STROKE);
            tick.setStrokeLineCap(StrokeLineCap.ROUND);
            tick.setStrokeLineJoin(StrokeLineJoin.ROUND);
            drawing.getChildren().add(tick);
        } else if ("VISITED".equals(state)) {
            styleClass = "state-visited";
            Arc half = new Arc(GRID_CENTRE, GRID_CENTRE, VISITED_FILL_RADIUS, VISITED_FILL_RADIUS,
                    VISITED_START_ANGLE, VISITED_EXTENT);
            half.setType(ArcType.ROUND);
            half.getStyleClass().add("state-half");
            drawing.getChildren().add(half);
        } else {
            styleClass = "state-unvisited";
        }
        Node icon = scaled(drawing, size);
        icon.getStyleClass().addAll("state-icon", styleClass);
        return icon;
    }

    private static Circle node(double[] xyRadius, String styleClass) {
        Circle circle = new Circle(xyRadius[0], xyRadius[1], xyRadius[2]);
        circle.getStyleClass().add(styleClass);
        return circle;
    }

    /**
     * Scales a drawing on the 24×24 grid to the given size.
     *
     * @param drawing the drawing
     * @param size    the size wanted, in pixels
     * @return a group holding the scaled drawing
     */
    private static Node scaled(Node drawing, double size) {
        double factor = size / GRID_SIZE;
        drawing.setScaleX(factor);
        drawing.setScaleY(factor);
        Group group = new Group(drawing);
        group.getStyleClass().add("icon-box");
        return group;
    }
}
