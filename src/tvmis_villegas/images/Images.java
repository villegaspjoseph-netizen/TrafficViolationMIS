package tvmis_villegas.images;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;

/**
 * Central access point for the application artwork.
 *
 * <p>All images live in this package so they are easy to find and replace:
 * {@code src/tvmis_villegas/images/}. When the project is packaged, the files
 * are read from the classpath ({@code /tvmis_villegas/images/}). During a run
 * from the IDE the loader also falls back to the source folder, so the artwork
 * shows up without rebuilding resources.</p>
 *
 * <p>To change an image, simply overwrite the file with the same name — no
 * code changes are needed.</p>
 */
public final class Images {

    /** Official TVMIS circular badge (transparent PNG). */
    public static final String BADGE = "tvmis_badge.png";

    /** Official LTO / DOTr two-seal artwork used in the login header. */
    public static final String LTO_SEALS = "lto_seals.png";

    /** Night-checkpoint photograph used by the login and registration screens. */
    public static final String LOGIN_BACKGROUND = "login_background.jpg";

    private static final String RESOURCE_ROOT = "/tvmis_villegas/images/";
    private static final String SOURCE_ROOT = "src/tvmis_villegas/images/";

    private Images() {
        // utility class
    }

    /**
     * Loads an image by file name from this package.
     *
     * @return the image, or {@code null} when it is not installed
     */
    public static BufferedImage load(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        try (InputStream in = Images.class.getResourceAsStream(RESOURCE_ROOT + name)) {
            if (in != null) {
                return ImageIO.read(in);
            }
        } catch (Exception ignored) {
            // Fall back to the source folder below.
        }
        File file = sourceFile(name);
        if (file != null) {
            try {
                return ImageIO.read(file);
            } catch (Exception ignored) {
                // The caller decides what to do without the artwork.
            }
        }
        return null;
    }

    /**
     * Finds an image in the source package. Tries the current working
     * directory first (NetBeans runs from the project root) and then walks up
     * from the compiled classes location, so the artwork also loads when the
     * application is started from another directory.
     */
    private static File sourceFile(String name) {
        File direct = new File(SOURCE_ROOT + name);
        if (direct.isFile()) {
            return direct;
        }
        try {
            File dir = new File(Images.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            for (int i = 0; i < 4 && dir != null; i++) {
                File candidate = new File(dir, SOURCE_ROOT + name);
                if (candidate.isFile()) {
                    return candidate;
                }
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
            // No code-source fallback available.
        }
        return null;
    }

    /**
     * Loads an image and scales it to the requested height, keeping its
     * aspect ratio. Returns {@code null} when the image is missing.
     */
    public static Icon icon(String name, int height) {
        BufferedImage source = load(name);
        if (source == null || height <= 0) {
            return null;
        }
        int width = Math.max(1, Math.round(source.getWidth() * (height / (float) source.getHeight())));
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return new ImageIcon(scaled);
    }

    /** TVMIS badge at the requested pixel height, or {@code null} if missing. */
    public static Icon badge(int height) {
        return icon(BADGE, height);
    }

    /** Login/registration photo, or {@code null} if missing. */
    public static BufferedImage loginBackground() {
        return load(LOGIN_BACKGROUND);
    }
}
