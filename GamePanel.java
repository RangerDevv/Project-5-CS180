import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.List;

/**
 * The main game panel that manages the game loop, rendering,
 * sprite collection, and keyboard input. Extends JPanel and
 * implements both Runnable (for the game loop thread) and
 * KeyListener (for input handling).
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
public class GamePanel extends JPanel implements Runnable, KeyListener {

    /** Target frames per second. */
    public static final int TARGET_FPS = 60;

    /** The width of the panel. */
    public static final int WIDTH = 800;

    /** The height of the panel. */
    public static final int HEIGHT = 600;

    /** The background color of the game panel. */
    private final Color backgroundColor;

    /** All sprites currently in the game. */
    private final List<PixelSprite> sprites;

    /** The game loop thread. */
    private Thread gameThread;

    /** Flag controlling whether the game loop is running. */
    private boolean running;

    /** Tracks which keys are currently pressed. */
    private final boolean[] keys;

    /** Current FPS counter for display. */
    private int currentFPS;

    /**
     * Creates a new GamePanel with the specified background color.
     *
     * @param bgColor the background color of the game panel
     */
    public GamePanel(Color bgColor) {
        this.backgroundColor = bgColor;
        this.sprites = new ArrayList<>();
        this.keys = new boolean[256];
        this.running = false;
        this.currentFPS = 0;

        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(backgroundColor);
        setFocusable(true);
        addKeyListener(this);
    }

    /**
     * Starts the game loop in a separate thread.
     */
    public void startGameLoop() {
        if (gameThread == null) {
            gameThread = new Thread(this, "GameLoop");
            gameThread.start();
        }
    }

    /**
     * Stops the game loop.
     */
    public void stopGameLoop() {
        running = false;
        if (gameThread != null) {
            try {
                gameThread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * The main game loop. Runs at TARGET_FPS, calling update()
     * and repaint() each frame with proper timing.
     */
    @Override
    public void run() {
        running = true;

        final long targetTime = 1000000000L / TARGET_FPS; // nanoseconds per frame
        long lastTime = System.nanoTime();
        long accumulator = 0;
        int frameCount = 0;
        long fpsTimer = System.nanoTime();

        while (running) {
            long now = System.nanoTime();
            long elapsed = now - lastTime;
            lastTime = now;
            accumulator += elapsed;

            // Update logic at fixed timestep
            while (accumulator >= targetTime) {
                update();
                accumulator -= targetTime;
            }

            // Render
            repaint();

            // FPS calculation
            frameCount++;
            if (now - fpsTimer >= 1000000000L) {
                currentFPS = frameCount;
                frameCount = 0;
                fpsTimer = now;
            }

            // Simple frame pacing
            long frameTime = System.nanoTime() - now;
            long sleepTime = (targetTime - frameTime) / 1000000;
            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    // Restore interrupt flag and exit loop
                    Thread.currentThread().interrupt();
                    running = false;
                }
            }
        }
    }

    /**
     * Updates all active sprites in the game.
     * Override or extend this method for global game logic.
     */
    protected void update() {
        for (PixelSprite sprite : sprites) {
            if (sprite.isActive()) {
                sprite.update();
            }
        }
        // Remove inactive sprites
        sprites.removeIf(s -> !s.isActive());
    }

    /**
     * Renders all sprites and any HUD/UI elements.
     *
     * @param g the Graphics object provided by Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // Enable antialiasing for smoother rendering
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw all sprites
        for (PixelSprite sprite : sprites) {
            sprite.draw(g2d);
        }

        // Draw FPS counter
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g2d.drawString("FPS: " + currentFPS, 8, 16);
    }

    /**
     * Adds a sprite to the game world.
     *
     * @param sprite the PixelSprite to add
     */
    public void addSprite(PixelSprite sprite) {
        sprites.add(sprite);
    }

    /**
     * Removes a sprite from the game world.
     *
     * @param sprite the PixelSprite to remove
     */
    public void removeSprite(PixelSprite sprite) {
        sprites.remove(sprite);
    }

    /**
     * Returns an unmodifiable view of all sprites.
     *
     * @return list of all sprites
     */
    public List<PixelSprite> getSprites() {
        return sprites;
    }

    // ========== KeyListener Implementation ==========

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = true;
        }
        onKeyPressed(code);
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = false;
        }
        onKeyReleased(code);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // Not used; override onKeyTyped for character-level input
    }

    /**
     * Hook method called when a key is pressed. Override for custom behavior.
     *
     * @param keyCode the KeyEvent code of the pressed key
     */
    protected void onKeyPressed(int keyCode) {
        // Default: no action
    }

    /**
     * Hook method called when a key is released. Override for custom behavior.
     *
     * @param keyCode the KeyEvent code of the released key
     */
    protected void onKeyReleased(int keyCode) {
        // Default: no action
    }

    /**
     * Checks whether a key is currently being held down.
     *
     * @param keyCode the KeyEvent code to check
     * @return true if the key is pressed
     */
    public boolean isKeyDown(int keyCode) {
        if (keyCode >= 0 && keyCode < keys.length) {
            return keys[keyCode];
        }
        return false;
    }

    // ========== Additional Utility Methods ==========

    /** @return the panel width */
    public int getPanelWidth() {
        return WIDTH;
    }

    /** @return the panel height */
    public int getPanelHeight() {
        return HEIGHT;
    }

    /** @return the current FPS */
    public int getCurrentFPS() {
        return currentFPS;
    }
}
