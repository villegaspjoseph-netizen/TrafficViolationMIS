package tvmis_villegas.fx.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

/**
 * Crisp 24x24 vector SVG icon factory. Replaces bitmap/Swing icons and avoids
 * emoji glyphs across the entire JavaFX UI.
 */
public final class FxIcons {

    public enum Kind {
        DASHBOARD,
        USERS,
        USER_PLUS,
        SHIELD,
        CAR,
        ALERT,
        DOCUMENT,
        RECEIPT,
        COINS,
        HISTORY,
        SEARCH,
        PLUS,
        EDIT,
        TRASH,
        CHECK,
        CLOSE,
        EYE,
        EYE_OFF,
        LOCK,
        LOGOUT,
        REFRESH,
        PRINTER,
        DOWNLOAD,
        BUILDING,
        CLOCK,
        CHEVRON_RIGHT,
        INFO,
        FILTER,
        ARCHIVE
    }

    private FxIcons() {
    }

    public static Node icon(Kind kind, double size, String hexColor) {
        return icon(kind, size, Color.web(hexColor));
    }

    public static Node icon(Kind kind, double size, Color color) {
        SVGPath path = new SVGPath();
        path.setContent(svgData(kind));
        path.setFill(Color.TRANSPARENT);
        path.setStroke(color);
        path.setStrokeWidth(1.9);
        path.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        path.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);

        double scale = size / 24.0;
        Group g = new Group(path);
        g.setScaleX(scale);
        g.setScaleY(scale);

        javafx.scene.layout.StackPane box = new javafx.scene.layout.StackPane(g);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }

    private static String svgData(Kind kind) {
        return switch (kind) {
            case DASHBOARD ->
                "M3 3h7v9H3zM14 3h7v5h-7zM14 12h7v9h-7zM3 16h7v5H3z";
            case USERS ->
                "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M22 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75";
            case USER_PLUS ->
                "M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2 M8.5 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M20 8v6 M23 11h-6";
            case SHIELD ->
                "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z";
            case CAR ->
                "M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2 M7 17a2 2 0 1 0 4 0 2 2 0 1 0-4 0 M15 17a2 2 0 1 0 4 0 2 2 0 1 0-4 0 M9 17h6";
            case ALERT ->
                "M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z M12 9v4 M12 17h.01";
            case DOCUMENT ->
                "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8 M10 9H8";
            case RECEIPT ->
                "M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1z M8 7h8 M8 11h8 M8 15h5";
            case COINS ->
                "M8 8a6 3 0 1 0 12 0 6 3 0 1 0-12 0 M20 8v4c0 1.66-2.69 3-6 3s-6-1.34-6-3V8 M4 12v4c0 1.66 2.69 3 6 3 M4 16v4c0 1.66 2.69 3 6 3";
            case HISTORY ->
                "M3 12a9 9 0 1 0 3-6.7L3 8 M3 3v5h5 M12 7v5l3 2";
            case SEARCH ->
                "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M21 21l-4.35-4.35";
            case PLUS ->
                "M12 5v14 M5 12h14";
            case EDIT ->
                "M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7 M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z";
            case TRASH ->
                "M3 6h18 M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2 M10 11v6 M14 11v6";
            case CHECK ->
                "M20 6L9 17l-5-5";
            case CLOSE ->
                "M18 6L6 18 M6 6l12 12";
            case EYE ->
                "M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z";
            case EYE_OFF ->
                "M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94 M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19 M1 1l22 22";
            case LOCK ->
                "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z M7 11V7a5 5 0 0 1 10 0v4";
            case LOGOUT ->
                "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4 M16 17l5-5-5-5 M21 12H9";
            case REFRESH ->
                "M23 4v6h-6 M1 20v-6h6 M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15";
            case PRINTER ->
                "M6 9V2h12v7 M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2 M6 14h12v8H6z";
            case DOWNLOAD ->
                "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3";
            case BUILDING ->
                "M3 21h18 M5 21V7l8-4v18 M19 21V11l-6-4 M9 9v.01 M9 13v.01 M9 17v.01";
            case CLOCK ->
                "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 6v6l4 2";
            case CHEVRON_RIGHT ->
                "M9 18l6-6-6-6";
            case INFO ->
                "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 16v-4 M12 8h.01";
            case FILTER ->
                "M22 3H2l8 9.46V19l4 2v-8.54L22 3z";
            case ARCHIVE ->
                "M21 8v13H3V8 M1 3h22v5H1z M10 12h4";
        };
    }
}
