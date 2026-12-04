package view.components;

import javafx.scene.Group;
import javafx.scene.Node;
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

        private final String path;

        Shape(String path) {
            this.path = path;
        }
    }

    /** The logo's branches, on the 24×24 grid. */
    private static final String LOGO_BRANCHES = "M12 20.5V9.5M12 13.5 7 8.5M12 13.5l5-5M8.5 20.5h7";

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
        branches.setStrokeWidth(2.2);
        branches.setStrokeLineCap(StrokeLineCap.ROUND);
        branches.setStrokeLineJoin(StrokeLineJoin.ROUND);

        Circle left = node(6.5, 7.5, 2, "logo-node");
        Circle middle = node(12, 6.5, 2, "logo-node");
        Circle right = node(17.5, 7.5, 2, "logo-node");
        Circle innerLeft = node(8.8, 11, 1.3, "logo-node-light");
        Circle innerRight = node(15.2, 11, 1.3, "logo-node-light");

        Group drawing = new Group(branches, left, middle, right, innerLeft, innerRight);
        drawing.getStyleClass().add("logo");
        return scaled(drawing, size);
    }

    private static Circle node(double x, double y, double radius, String styleClass) {
        Circle circle = new Circle(x, y, radius);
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
        double factor = size / 24;
        drawing.setScaleX(factor);
        drawing.setScaleY(factor);
        Group group = new Group(drawing);
        group.getStyleClass().add("icon-box");
        return group;
    }
}
