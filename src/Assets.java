import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads and caches the pixel-art images from the {@code assets/} folder,
 * and provides helpers for producing polarity-tinted and pre-scaled
 * variants of those images. All variants are cached so the game loop
 * never re-reads or re-filters an image at draw time.
 *
 * @author Purdue CS
 * @version December 4, 2026
 */
public final class Assets {

    /** Raw loaded images keyed by filename. */
    private static final Map<String, BufferedImage> images = new HashMap<>();

    /** Derived (tinted/scaled) variants keyed by a descriptor string. */
    private static final Map<String, BufferedImage> variants = new HashMap<>();

    /** Candidate directories to search for an asset file. */
    private static final String[] DIRECTORIES = {
        "assets/", "src/assets/", "../assets/", ""
    };

    /**
     * Private constructor; this is a static utility class.
     */
    private Assets() {
        // no instances
    }

    /**
     * Loads (and caches) the named image from the assets folder.
     * If the file cannot be found, returns a small magenta placeholder
     * circle so rendering never crashes.
     *
     * @param name the image filename, e.g. {@code "ship_1.png"}
     * @return the loaded image in ARGB form, never {@code null}
     */
    public static synchronized BufferedImage get(String name) {
        BufferedImage img = images.get(name);
        if (img != null) {
            return img;
        }
        for (String dir : DIRECTORIES) {
            File file = new File(dir + name);
            if (file.isFile()) {
                try {
                    img = ImageIO.read(file);
                } catch (IOException e) {
                    img = null;
                }
                if (img != null) {
                    break;
                }
            }
        }
        if (img == null) {
            System.err.println("Warning: could not load asset '" + name
                    + "'; using placeholder.");
            img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.MAGENTA);
            g.fillOval(0, 0, 15, 15);
            g.dispose();
        }
        if (img.getType() != BufferedImage.TYPE_INT_ARGB) {
            BufferedImage argb = new BufferedImage(
                    img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = argb.createGraphics();
            g.drawImage(img, 0, 0, null);
            g.dispose();
            img = argb;
        }
        images.put(name, img);
        return img;
    }

    /**
     * Returns a cached copy of the named image recolored toward the
     * given tint while preserving its alpha and shading detail.
     *
     * @param name     the image filename
     * @param tint     the color to tint toward
     * @param strength blend amount in {@code [0, 1]}
     * @return the tinted image (cached)
     */
    public static synchronized BufferedImage tinted(String name, Color tint,
                                                    float strength) {
        String key = "tint|" + name + "|" + tint.getRGB() + "|" + strength;
        BufferedImage cached = variants.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage src = get(name);
        BufferedImage out = new BufferedImage(
                src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.setComposite(java.awt.AlphaComposite.getInstance(
                java.awt.AlphaComposite.SRC_ATOP, Math.max(0f, Math.min(1f, strength))));
        g.setColor(tint);
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.dispose();
        variants.put(key, out);
        return out;
    }

    /**
     * Returns a cached copy of the named image resized to the given
     * dimensions using bilinear smoothing.
     *
     * @param name the image filename
     * @param w    the target width
     * @param h    the target height
     * @return the scaled image (cached)
     */
    public static synchronized BufferedImage scaled(String name, int w, int h) {
        String key = "scale|" + name + "|" + w + "x" + h;
        BufferedImage cached = variants.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage out = scaleTo(get(name), w, h);
        variants.put(key, out);
        return out;
    }

    /**
     * Returns a cached copy of the named tinted image resized to the
     * given dimensions.
     *
     * @param name     the image filename
     * @param tint     the color to tint toward
     * @param strength blend amount in {@code [0, 1]}
     * @param w        the target width
     * @param h        the target height
     * @return the tinted and scaled image (cached)
     */
    public static synchronized BufferedImage tintedScaled(String name, Color tint,
                                                          float strength,
                                                          int w, int h) {
        String key = "tintscale|" + name + "|" + tint.getRGB() + "|"
                + strength + "|" + w + "x" + h;
        BufferedImage cached = variants.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage out = scaleTo(tinted(name, tint, strength), w, h);
        variants.put(key, out);
        return out;
    }

    /**
     * Scales an image to the requested size with smooth interpolation.
     *
     * @param src the source image
     * @param w   the target width
     * @param h   the target height
     * @return a new scaled ARGB image
     */
    private static BufferedImage scaleTo(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
