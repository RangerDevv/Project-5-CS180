import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Represents a pixel-art sprite in the game world.
 * Holds an image, position, velocity, and handles
 * its own update and draw logic.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
public class PixelSprite {

    /** The loaded image for this sprite. */
    protected BufferedImage image;

    /** X-coordinate position on the panel. */
    protected int x;

    /** Y-coordinate position on the panel. */
    protected int y;

    /** Horizontal velocity (pixels per frame). */
    protected double velX;

    /** Vertical velocity (pixels per frame). */
    protected double velY;

    /** Whether this sprite is currently active in the game. */
    protected boolean active;

    /**
     * Creates a PixelSprite by loading an image from the resources folder.
     *
     * @param imagePath the filename of the image (e.g. "sprite.png")
     * @param startX    the initial x position
     * @param startY    the initial y position
     */
    public PixelSprite(String imagePath, int startX, int startY) {
        this.x = startX;
        this.y = startY;
        this.velX = 0;
        this.velY = 0;
        this.active = true;
        loadImage(imagePath);
    }

    /**
     * Creates a PixelSprite with a pre-loaded image.
     *
     * @param img    the BufferedImage to use
     * @param startX the initial x position
     * @param startY the initial y position
     */
    public PixelSprite(BufferedImage img, int startX, int startY) {
        this.image = img;
        this.x = startX;
        this.y = startY;
        this.velX = 0;
        this.velY = 0;
        this.active = true;
    }

    /**
     * Attempts to load an image from the src/resources directory.
     * Falls back to a placeholder rectangle if the image cannot be found.
     *
     * @param imagePath the filename of the image
     */
    protected void loadImage(String imagePath) {
        try {
            File file = new File("src/resources/" + imagePath);
            if (!file.exists()) {
                file = new File(imagePath);
            }
            image = ImageIO.read(file);
        } catch (IOException e) {
            // Create a placeholder colored rectangle if image not found
            image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setColor(Color.MAGENTA);
            g.fillRect(0, 0, 32, 32);
            g.setColor(Color.WHITE);
            g.drawString("?", 12, 20);
            g.dispose();
            System.err.println("Warning: Could not load image '" + imagePath + "'. Using placeholder.");
        }
    }

    /**
     * Updates the sprite's position based on its velocity.
     * Override this method for custom behavior (animations, AI, etc.).
     */
    public void update() {
        x += velX;
        y += velY;
    }

    /**
     * Draws the sprite onto the given Graphics2D context.
     * Override for custom rendering (rotation, scaling, effects).
     *
     * @param g the Graphics2D context to draw onto
     */
    public void draw(Graphics2D g) {
        if (active && image != null) {
            g.drawImage(image, x, y, null);
        }
    }

    // ========== Getters and Setters ==========

    /** @return the current x position */
    public int getX() {
        return x;
    }

    /** @return the current y position */
    public int getY() {
        return y;
    }

    /** @param x the new x position */
    public void setX(int x) {
        this.x = x;
    }

    /** @param y the new y position */
    public void setY(int y) {
        this.y = y;
    }

    /** @return the horizontal velocity */
    public double getVelX() {
        return velX;
    }

    /** @return the vertical velocity */
    public double getVelY() {
        return velY;
    }

    /** @param velX the new horizontal velocity */
    public void setVelX(double velX) {
        this.velX = velX;
    }

    /** @param velY the new vertical velocity */
    public void setVelY(double velY) {
        this.velY = velY;
    }

    /** Sets both velocities at once. */
    public void setVelocity(double vx, double vy) {
        this.velX = vx;
        this.velY = vy;
    }

    /** @return the sprite's bounding rectangle */
    public Rectangle getBounds() {
        if (image != null) {
            return new Rectangle(x, y, image.getWidth(), image.getHeight());
        }
        return new Rectangle(x, y, 0, 0);
    }

    /** @return true if this sprite is active and should be updated/drawn */
    public boolean isActive() {
        return active;
    }

    /** @param active whether this sprite should be active */
    public void setActive(boolean active) {
        this.active = active;
    }

    /** @return the sprite's image */
    public BufferedImage getImage() {
        return image;
    }

    /** @param image the new image for this sprite */
    public void setImage(BufferedImage image) {
        this.image = image;
    }
}
