package tvmis_villegas.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.Icon;
import javax.swing.ImageIcon;

/**
 * Programmatic professional icon system for TVMIS.
 *
 * <p>All icons are drawn in code using {@link Graphics2D} vector shapes — no
 * external image files, no emojis, no external icon fonts. Every icon uses a
 * consistent 2px stroke with round caps and joins, rendered at 24×24 dp and
 * scaled to the requested size. Colors follow the {@link UiKit} palette
 * ({@code NAVY} / {@code ROYAL} / {@code GREEN} / {@code RED} / {@code AMBER}).
 *
 * <p>Usage:
 * <pre>
 *   Icon search = Icons.get(Icons.Kind.SEARCH, 20, UiKit.ROYAL);
 *   JButton btn = UiKit.primaryButton("Search", search);
 * </pre>
 */
public final class Icons {

    private static final int BASE = 24; // canonical icon grid
    private static final float STROKE = 2.0f;

    private Icons() {
        // utility class
    }

    /** Canonical icon identifiers. */
    public enum Kind {
        DASHBOARD, SEARCH, SAVE, DELETE, EDIT, PRINT, PDF, USER, VEHICLE,
        VIOLATION, SETTINGS, LOGOUT, REFRESH, ADD, FILTER, CHEVRON_DOWN,
        ID_CARD, DOCUMENT, WARNING, SUCCESS, INFO, PERSONNEL, TOP_PERMIT,
        APPREHENSION, FINE, ARCHIVE, REGISTER
    }

    /**
     * Draws the requested icon as a {@link javax.swing.Icon}.
     *
     * @param kind   the icon to draw
     * @param size   target pixel size (width == height)
     * @param color  stroke color
     * @return a scalable {@link Icon}, or {@code null} if size is invalid
     */
    public static Icon get(Kind kind, int size, Color color) {
        if (size <= 0) return null;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(color);
        g.setStroke(new BasicStroke(STROKE * size / (float) BASE,
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        float scale = size / (float) BASE;
        AffineTransform at = AffineTransform.getScaleInstance(scale, scale);
        Shape shape = shapeFor(kind);
        if (shape != null) {
            g.draw(at.createTransformedShape(shape));
        }
        g.dispose();
        return new ImageIcon(img);
    }

    /** Draws the icon filled (solid) rather than stroked. */
    public static Icon getFilled(Kind kind, int size, Color color) {
        if (size <= 0) return null;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        float scale = size / (float) BASE;
        AffineTransform at = AffineTransform.getScaleInstance(scale, scale);
        Shape shape = shapeFor(kind);
        if (shape != null) {
            g.fill(at.createTransformedShape(shape));
        }
        g.dispose();
        return new ImageIcon(img);
    }

    // ------------------------------------------------------------------
    // Icon shape definitions (canonical 24×24 grid)
    // ------------------------------------------------------------------

    private static Shape rect(float x, float y, float w, float h) {
        return new Rectangle2D.Float(x, y, w, h);
    }

    private static Shape line(float x1, float y1, float x2, float y2) {
        return new Line2D.Float(x1, y1, x2, y2);
    }

    private static GeneralPath path(float[][] pts, boolean close) {
        GeneralPath p = new GeneralPath();
        p.moveTo(pts[0][0], pts[0][1]);
        for (int i = 1; i < pts.length; i++) p.lineTo(pts[i][0], pts[i][1]);
        if (close) p.closePath();
        return p;
    }

    /**
     * Returns the canonical shape for each icon kind. Coordinates are in the
     * 24×24 grid; {@link #get} scales them to the requested size.
     */
    private static Shape shapeFor(Kind kind) {
        switch (kind) {
            // ---- DASHBOARD: grid of four squares ----
            case DASHBOARD:
                return path(new float[][]{
                    {4, 4}, {10, 4}, {10, 10}, {4, 10}, {4, 4},
                    {14, 4}, {20, 4}, {20, 10}, {14, 10}, {14, 4},
                    {4, 14}, {10, 14}, {10, 20}, {4, 20}, {4, 14},
                    {14, 14}, {20, 14}, {20, 20}, {14, 20}, {14, 14}
                }, false);

            // ---- SEARCH: magnifying glass ----
            case SEARCH:
                return path(new float[][]{
                    {6, 6}, {10, 6}, {14, 10}, {16, 12}, {16, 14},
                    {14, 16}, {12, 17}, {10, 17}, {8, 16}, {7, 15},
                    {6, 13}, {6, 11}, {7, 9}, {8, 8}, {9, 7}, {10, 6}
                }, false);

            // ---- SAVE: floppy disk ----
            case SAVE:
                return path(new float[][]{
                    {6, 4}, {18, 4}, {18, 10}, {14, 10}, {14, 14},
                    {18, 14}, {18, 20}, {6, 20}, {6, 14}, {10, 14},
                    {10, 10}, {6, 10}, {6, 4}
                }, false);

            // ---- DELETE: trash can ----
            case DELETE:
                return path(new float[][]{
                    {8, 6}, {8, 8}, {6, 8}, {6, 12}, {4, 12}, {4, 20},
                    {20, 20}, {20, 12}, {18, 12}, {18, 8}, {16, 8}, {16, 6},
                    {14, 6}, {14, 8}, {12, 8}, {12, 6}, {10, 6}, {10, 8},
                    {8, 8}, {8, 6}
                }, false);

            // ---- EDIT: pencil ----
            case EDIT:
                return path(new float[][]{
                    {3, 17}, {7, 13}, {12, 8}, {15, 5}, {17, 3}, {19, 5},
                    {17, 7}, {12, 12}, {8, 16}, {5, 19}, {3, 17}
                }, false);

            // ---- PRINT: printer ----
            case PRINT:
                return path(new float[][]{
                    {8, 4}, {16, 4}, {16, 8}, {18, 8}, {18, 12}, {16, 12},
                    {16, 16}, {8, 16}, {8, 12}, {6, 12}, {6, 8}, {8, 8},
                    {8, 4}
                }, false);

            // ---- PDF: document with folded corner ----
            case PDF:
                return path(new float[][]{
                    {6, 4}, {18, 4}, {18, 16}, {12, 16}, {12, 10},
                    {10, 10}, {10, 16}, {6, 16}, {6, 4}, {18, 4}
                }, false);

            // ---- USER: person silhouette ----
            case USER:
                return path(new float[][]{
                    {12, 4}, {14, 4}, {16, 6}, {17, 9}, {17, 13}, {15, 13},
                    {15, 16}, {12, 16}, {9, 16}, {9, 13}, {7, 13}, {7, 9},
                    {8, 6}, {10, 4}, {12, 4}
                }, false);

            // ---- VEHICLE: car side profile ----
            case VEHICLE:
                return path(new float[][]{
                    {4, 14}, {6, 12}, {8, 10}, {10, 8}, {14, 8}, {16, 10},
                    {18, 12}, {19, 14}, {20, 14}, {20, 18}, {18, 18}, {18, 20},
                    {6, 20}, {6, 18}, {4, 18}, {4, 14}
                }, false);

            // ---- VIOLATION: triangle with exclamation ----
            case VIOLATION:
                return path(new float[][]{
                    {12, 4}, {4, 20}, {20, 20}, {12, 4}
                }, false);

            // ---- SETTINGS: gear ----
            case SETTINGS:
                GeneralPath gear = new GeneralPath();
                gear.moveTo(14, 2);
                gear.lineTo(15.4f, 4.6f);
                gear.lineTo(18, 5);
                gear.lineTo(16.6f, 7.4f);
                gear.lineTo(16, 10);
                gear.lineTo(18.4f, 11.4f);
                gear.lineTo(19, 14);
                gear.lineTo(16.6f, 15.4f);
                gear.lineTo(16, 18);
                gear.lineTo(14, 18);
                gear.lineTo(12.4f, 15.4f);
                gear.lineTo(12, 14);
                gear.lineTo(9.6f, 15.4f);
                gear.lineTo(7, 14);
                gear.lineTo(7.6f, 11.4f);
                gear.lineTo(8, 10);
                gear.lineTo(7.4f, 7.4f);
                gear.lineTo(7, 5);
                gear.lineTo(9.6f, 4.6f);
                gear.lineTo(10, 2);
                gear.lineTo(12, 2);
                gear.lineTo(12.4f, 4.6f);
                gear.lineTo(14, 5);
                gear.lineTo(14, 2);
                gear.closePath();
                return gear;

            // ---- LOGOUT: door with arrow ----
            case LOGOUT:
                return path(new float[][]{
                    {6, 4}, {18, 4}, {18, 20}, {6, 20}, {6, 4},
                    {12, 10}, {12, 14}, {18, 12}
                }, false);

            // ---- REFRESH: circular arrow ----
            case REFRESH:
                return path(new float[][]{
                    {12, 4}, {16, 8}, {14, 8}, {14, 12}, {16, 12},
                    {16, 16}, {12, 20}, {8, 20}, {8, 16}, {10, 16},
                    {10, 12}, {8, 12}, {8, 8}, {12, 8}
                }, false);

            // ---- ADD: plus ----
            case ADD:
                return path(new float[][]{
                    {12, 6}, {12, 10}, {6, 10}, {6, 12}, {12, 12},
                    {12, 18}, {14, 18}, {14, 12}, {18, 12}, {18, 10},
                    {14, 10}, {14, 6}, {12, 6}
                }, false);

            // ---- FILTER: funnel ----
            case FILTER:
                return path(new float[][]{
                    {4, 6}, {12, 2}, {20, 6}, {20, 10}, {16, 10},
                    {16, 14}, {12, 14}, {12, 10}, {8, 10}, {8, 14},
                    {4, 14}, {4, 10}, {16, 10}
                }, false);

            // ---- CHEVRON_DOWN ----
            case CHEVRON_DOWN:
                return path(new float[][]{
                    {8, 8}, {12, 12}, {16, 8}
                }, false);

            // ---- ID_CARD: card with photo and lines ----
            case ID_CARD:
                return path(new float[][]{
                    {6, 6}, {18, 6}, {18, 18}, {6, 18}, {6, 6},
                    {9, 9}, {13, 9}, {13, 13}, {9, 13}, {9, 9},
                    {8, 15}, {16, 15}
                }, false);

            // ---- DOCUMENT: page ----
            case DOCUMENT:
                return path(new float[][]{
                    {8, 2}, {18, 2}, {18, 12}, {12, 12}, {12, 6},
                    {8, 6}, {8, 2}, {8, 2}, {8, 18}, {18, 18},
                    {18, 12}
                }, false);

            // ---- WARNING: triangle ----
            case WARNING:
                return path(new float[][]{
                    {12, 4}, {4, 20}, {20, 20}, {12, 4}
                }, false);

            // ---- SUCCESS: checkmark ----
            case SUCCESS:
                return path(new float[][]{
                    {6, 12}, {9, 15}, {18, 6}, {16, 4}, {9, 15}, {6, 12}
                }, false);

            // ---- INFO: circle with i ----
            case INFO:
                return path(new float[][]{
                    {12, 4}, {14, 4}, {16, 6}, {17, 9}, {17, 13},
                    {16, 16}, {14, 17}, {12, 17}, {10, 16}, {9, 13},
                    {9, 9}, {10, 6}, {12, 4}
                }, false);

            // ---- PERSONNEL: user with badge ----
            case PERSONNEL:
                return path(new float[][]{
                    {12, 4}, {15, 7}, {16, 10}, {16, 14}, {14, 14},
                    {14, 17}, {12, 17}, {10, 17}, {10, 14}, {8, 14},
                    {8, 10}, {9, 7}, {12, 4}
                }, false);

            // ---- TOP_PERMIT: document with seal ----
            case TOP_PERMIT:
                return path(new float[][]{
                    {7, 3}, {17, 3}, {17, 13}, {13, 13}, {13, 7},
                    {7, 7}, {7, 3}, {13, 7}, {11, 9}, {13, 9},
                    {13, 11}, {11, 11}, {11, 9}
                }, false);

            // ---- APPREHENSION: clipboard with flag ----
            case APPREHENSION:
                return path(new float[][]{
                    {6, 6}, {10, 6}, {10, 18}, {6, 18}, {6, 6},
                    {12, 6}, {16, 6}, {14, 10}, {12, 6}
                }, false);

            // ---- FINE: coin ----
            case FINE:
                return path(new float[][]{
                    {6, 6}, {6, 18}, {18, 18}, {18, 6}, {6, 6}
                }, false);

            // ---- ARCHIVE: box ----
            case ARCHIVE:
                return path(new float[][]{
                    {6, 6}, {18, 6}, {18, 18}, {6, 18}, {6, 6},
                    {7, 10}, {17, 10}, {17, 14}, {7, 14}, {7, 10}
                }, false);

            // ---- REGISTER: user with plus ----
            case REGISTER:
                return path(new float[][]{
                    {12, 4}, {14, 4}, {16, 6}, {17, 9}, {17, 13},
                    {15, 13}, {15, 16}, {12, 16}, {9, 16}, {9, 13},
                    {7, 13}, {7, 9}, {8, 6}, {10, 4}, {12, 4},
                    {10, 10}, {10, 14}, {12, 14}, {12, 10}
                }, false);

            default:
                return null;
        }
    }
}
