import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.util.Random;

/**
 * The playable Ikaruga-style polarity game panel.
 *
 * <p>Extends {@link GamePanel} and drives a {@link GameModel}, implementing
 * a simple screen state machine: main menu, controls screen, gameplay,
 * and game over. The GameModel itself is pure Java; this class is the
 * bridge between Swing input/rendering and the game logic.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>Arrow keys &mdash; move the ship</li>
 *   <li>SPACE &mdash; shoot</li>
 *   <li>E &mdash; toggle polarity (CYAN / MAGENTA)</li>
 *   <li>P &mdash; pause / resume</li>
 *   <li>ESCAPE &mdash; back to menu (from game or pause)</li>
 *   <li>R &mdash; restart (from game over)</li>
 * </ul>
 *
 * @author Purdue CS
 * @version December 3, 2026
 */
public class PolarityGamePanel extends GamePanel {

    /** Width of the vertical playfield (matches GameModel/Player boundary). */
    public static final int PLAY_WIDTH = 600;

    /** Height of the vertical playfield (matches GameModel/Player boundary). */
    public static final int PLAY_HEIGHT = 800;

    /** Color used to render CYAN entities. */
    private static final Color CYAN_COLOR = new Color(0, 220, 255);

    /** Color used to render MAGENTA entities. */
    private static final Color MAGENTA_COLOR = new Color(255, 60, 220);

    /** High-contrast color for neutral UI text. */
    private static final Color UI_TEXT_COLOR = Color.WHITE;

    /** The screens this panel can display. */
    private enum Screen {
        /** The main menu. */
        MENU,
        /** The controls / help screen. */
        CONTROLS,
        /** Active gameplay (delegates pause/game-over to GameModel). */
        GAME
    }

    /** Menu choices, in navigation order. */
    private static final String[] MENU_OPTIONS = {"START GAME", "CONTROLS", "QUIT"};

    /** The pure-Java game model holding all gameplay state. */
    private final GameModel model;

    /** The current screen. */
    private Screen screen;

    /** Index of the highlighted menu option. */
    private int menuSelection;

    /** RNG used for enemy bullet spawning. */
    private final Random rng;

    /** Frame counter driving the enemy spawn cadence. */
    private int spawnTimer;

    /**
     * Creates the polarity game panel, initializing the model and
     * resizing the panel to the 600x800 vertical playfield.
     */
    public PolarityGamePanel() {
        super(Color.decode("#0a0a14"));
        this.model = new GameModel();
        this.screen = Screen.MENU;
        this.menuSelection = 0;
        this.rng = new Random();
        this.spawnTimer = 0;

        // Override the base 800x600 default with a vertical playfield.
        setPreferredSize(new Dimension(PLAY_WIDTH, PLAY_HEIGHT));
    }

    // ==================== Game loop integration ====================

    /**
     * Per-frame update. Handles continuous movement and firing input
     * via polled keys, advances the model, and spawns enemy fire
     * while gameplay is active.
     */
    @Override
    protected void update() {
        if (screen == Screen.GAME
                && model.getState() == GameModel.GameState.PLAYING) {

            // Continuous movement from held arrow keys.
            int dx = 0;
            int dy = 0;
            if (isKeyDown(KeyEvent.VK_LEFT)) {
                dx -= 1;
            }
            if (isKeyDown(KeyEvent.VK_RIGHT)) {
                dx += 1;
            }
            if (isKeyDown(KeyEvent.VK_UP)) {
                dy -= 1;
            }
            if (isKeyDown(KeyEvent.VK_DOWN)) {
                dy += 1;
            }
            if (dx != 0 || dy != 0) {
                model.handleMovement(dx, dy);
            }

            // Continuous fire while SPACE is held; the model throttles
            // with its own shoot cooldown.
            if (isKeyDown(KeyEvent.VK_SPACE)) {
                model.handleShoot();
            }

            model.update();
            maybeSpawnEnemyFire();
        }
    }

    /**
     * Spawns enemy bullets at an interval that slowly tightens over time.
     * Each volley fires a small cluster of alternating polarities so the
     * player must switch polarity to absorb rather than dodge.
     */
    private void maybeSpawnEnemyFire() {
        spawnTimer++;
        // Start at every 45 frames, speed up to a floor of 15 frames.
        int interval = Math.max(15, 45 - (spawnTimer / 600));
        if (spawnTimer % interval == 0) {
            int baseX = rng.nextInt(PLAY_WIDTH - 40);
            Polarity p = rng.nextBoolean() ? Polarity.CYAN : Polarity.MAGENTA;
            for (int i = 0; i < 3; i++) {
                int x = Math.max(0, Math.min(PLAY_WIDTH - 6, baseX + i * 14));
                model.spawnEnemyBullet(x, -10, p);
            }
            // Occasional mixed-polarity strafe.
            if (rng.nextInt(4) == 0) {
                Polarity other = (p == Polarity.CYAN)
                        ? Polarity.MAGENTA : Polarity.CYAN;
                int x = rng.nextInt(PLAY_WIDTH - 6);
                model.spawnEnemyBullet(x, -10, other);
            }
        }
    }

    // ==================== Rendering ====================

    /**
     * Renders the active screen (menu, controls, or gameplay) and the HUD.
     *
     * @param g the graphics context
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        switch (screen) {
            case MENU:
                drawMenu(g2d);
                break;
            case CONTROLS:
                drawControls(g2d);
                break;
            case GAME:
            default:
                drawGame(g2d);
                drawHud(g2d);
                break;
        }
    }

    /**
     * Draws the main menu: title and selectable options.
     *
     * @param g2d the graphics context
     */
    private void drawMenu(Graphics2D g2d) {
        int cx = PLAY_WIDTH / 2;

        // Title with polarity split coloring.
        g2d.setFont(new Font("Monospaced", Font.BOLD, 52));
        String title = "POLARITY";
        int titleWidth = g2d.getFontMetrics().stringWidth(title);
        g2d.setColor(CYAN_COLOR);
        g2d.drawString(title, cx - titleWidth / 2, 220);
        // Magenta shadow offset for a chromatic aberration look.
        g2d.setColor(new Color(MAGENTA_COLOR.getRed(),
                MAGENTA_COLOR.getGreen(), MAGENTA_COLOR.getBlue(), 110));
        g2d.drawString(title, cx - titleWidth / 2 + 3, 223);

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 16));
        g2d.setColor(UI_TEXT_COLOR);
        String subtitle = "SHOOT!  DODGE!  GET HIT!";
        int subWidth = g2d.getFontMetrics().stringWidth(subtitle);
        g2d.drawString(subtitle, cx - subWidth / 2, 260);

        // Menu options with cursor.
        g2d.setFont(new Font("Monospaced", Font.BOLD, 26));
        for (int i = 0; i < MENU_OPTIONS.length; i++) {
            int y = 380 + i * 50;
            String option = MENU_OPTIONS[i];
            int optionWidth = g2d.getFontMetrics().stringWidth(option);
            int x = cx - optionWidth / 2;

            if (i == menuSelection) {
                g2d.setColor(CYAN_COLOR);
                g2d.drawString("> " + option + " <", cx - (optionWidth + 60) / 2, y);
            } else {
                g2d.setColor(UI_TEXT_COLOR);
                g2d.drawString(option, x, y);
            }
        }

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g2d.setColor(new Color(150, 150, 160));
        String hint = "ARROWS: select   ENTER: confirm";
        int hintWidth = g2d.getFontMetrics().stringWidth(hint);
        g2d.drawString(hint, cx - hintWidth / 2, PLAY_HEIGHT - 60);
    }

    /**
     * Draws the controls/help screen.
     *
     * @param g2d the graphics context
     */
    private void drawControls(Graphics2D g2d) {
        int cx = PLAY_WIDTH / 2;

        g2d.setFont(new Font("Monospaced", Font.BOLD, 34));
        g2d.setColor(UI_TEXT_COLOR);
        String title = "CONTROLS";
        int titleWidth = g2d.getFontMetrics().stringWidth(title);
        g2d.drawString(title, cx - titleWidth / 2, 140);

        String[] lines = {
            "ARROW KEYS   Move the ship",
            "SPACE        Shoot",
            "E            Toggle polarity",
            "P            Pause / resume",
            "ESCAPE       Back to menu",
            "R            Restart (game over)",
            "",
            "Same-color bullets are ABSORBED.",
            "Opposite-color bullets deal DAMAGE."
        };
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 18));
        int y = 220;
        for (String line : lines) {
            int lineWidth = g2d.getFontMetrics().stringWidth(line);
            if (line.contains("ABSORBED")) {
                g2d.setColor(CYAN_COLOR);
            } else if (line.contains("DAMAGE")) {
                g2d.setColor(MAGENTA_COLOR);
            } else {
                g2d.setColor(UI_TEXT_COLOR);
            }
            g2d.drawString(line, cx - lineWidth / 2, y);
            y += 38;
        }

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g2d.setColor(new Color(150, 150, 160));
        String back = "Press ENTER or ESCAPE to go back";
        int backWidth = g2d.getFontMetrics().stringWidth(back);
        g2d.drawString(back, cx - backWidth / 2, PLAY_HEIGHT - 60);
    }

    /**
     * Draws the gameplay: player ship, bullets, and overlays.
     *
     * @param g2d the graphics context
     */
    private void drawGame(Graphics2D g2d) {
        Player p = model.getPlayer();
        Color playerColor = (p.getActivePolarity() == Polarity.CYAN)
                ? CYAN_COLOR : MAGENTA_COLOR;

        // Player bullets (drawn as filled circles centered at x, y).
        for (GameModel.Bullet b : model.getPlayerBullets()) {
            int cx = (int) b.getX();
            int cy = (int) b.getY();
            int r = b.getRadius();
            g2d.setColor((b.getPolarity() == Polarity.CYAN)
                    ? CYAN_COLOR : MAGENTA_COLOR);
            g2d.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        }

        // Enemy bullets (drawn as small diamonds centered at x, y).
        for (GameModel.Bullet b : model.getEnemyBullets()) {
            int cx = (int) b.getX();
            int cy = (int) b.getY();
            int r = b.getRadius();
            g2d.setColor((b.getPolarity() == Polarity.CYAN)
                    ? CYAN_COLOR : MAGENTA_COLOR);
            int[] xs = {cx, cx + r, cx, cx - r};
            int[] ys = {cy - r, cy, cy + r, cy};
            g2d.fillPolygon(xs, ys, 4);
        }

        // Player ship: a triangle "dart" pointing up.
        int px = p.getX();
        int py = p.getY();
        int pw = p.getWidth();
        int ph = p.getHeight();
        g2d.setColor(playerColor);
        int[] shipX = {px + pw / 2, px + pw, px + pw / 2, px};
        int[] shipY = {py, py + ph, py + ph * 3 / 4, py + ph};
        g2d.fillPolygon(shipX, shipY, 4);
        // Cockpit core.
        g2d.setColor(UI_TEXT_COLOR);
        g2d.fillOval(px + pw / 2 - 3, py + ph / 2 - 3, 6, 6);

        // Pause / game over overlays.
        if (model.getState() == GameModel.GameState.PAUSED) {
            drawOverlay(g2d, "PAUSED", "Press P to resume, ESC for menu");
        } else if (model.getState() == GameModel.GameState.GAME_OVER) {
            drawOverlay(g2d, "GAME OVER",
                    "Press R to restart, ESC for menu");
        }
    }

    /**
     * Draws a dimmed modal overlay with a title and hint line.
     *
     * @param g2d  the graphics context
     * @param title    the big centered title
     * @param hint     the smaller instruction line
     */
    private void drawOverlay(Graphics2D g2d, String title, String hint) {
        g2d.setColor(new Color(0, 0, 0, 170));
        g2d.fillRect(0, 0, PLAY_WIDTH, PLAY_HEIGHT);

        int cx = PLAY_WIDTH / 2;
        g2d.setFont(new Font("Monospaced", Font.BOLD, 44));
        int titleWidth = g2d.getFontMetrics().stringWidth(title);
        g2d.setColor(UI_TEXT_COLOR);
        g2d.drawString(title, cx - titleWidth / 2, PLAY_HEIGHT / 2 - 20);

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 16));
        int hintWidth = g2d.getFontMetrics().stringWidth(hint);
        g2d.drawString(hint, cx - hintWidth / 2, PLAY_HEIGHT / 2 + 20);
    }

    /**
     * Draws the HUD: score, lives, and the absorbed energy meter.
     *
     * @param g2d the graphics context
     */
    private void drawHud(Graphics2D g2d) {
        Player p = model.getPlayer();

        // Score (top right).
        g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
        g2d.setColor(UI_TEXT_COLOR);
        String scoreText = "SCORE " + model.getScore();
        int scoreWidth = g2d.getFontMetrics().stringWidth(scoreText);
        g2d.drawString(scoreText, PLAY_WIDTH - scoreWidth - 10, 24);

        // Lives as ship icons (top left, after the FPS line at y=16).
        g2d.drawString("LIVES", 10, 52);
        for (int i = 0; i < p.getLives(); i++) {
            int ix = 70 + i * 22;
            int iy = 40;
            g2d.setColor((p.getActivePolarity() == Polarity.CYAN)
                    ? CYAN_COLOR : MAGENTA_COLOR);
            int[] xs = {ix + 7, ix + 14, ix + 7, ix};
            int[] ys = {iy, iy + 12, iy + 9, iy + 12};
            g2d.fillPolygon(xs, ys, 4);
        }

        // Energy meter (bottom).
        int barWidth = PLAY_WIDTH - 20;
        int barHeight = 12;
        int barX = 10;
        int barY = PLAY_HEIGHT - 26;
        g2d.setColor(new Color(60, 60, 70));
        g2d.fillRect(barX, barY, barWidth, barHeight);
        int filled = (int) ((double) p.getAbsorbedEnergy()
                / Player.MAX_ABSORBED_ENERGY * barWidth);
        g2d.setColor(CYAN_COLOR);
        g2d.fillRect(barX, barY, filled, barHeight);
        g2d.setColor(UI_TEXT_COLOR);
        g2d.drawRect(barX, barY, barWidth, barHeight);
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g2d.drawString("ENERGY " + p.getAbsorbedEnergy()
                + "/" + Player.MAX_ABSORBED_ENERGY, barX, barY - 5);

        // Current polarity indicator.
        String pol = "POLARITY: " + p.getActivePolarity();
        g2d.setColor((p.getActivePolarity() == Polarity.CYAN)
                ? CYAN_COLOR : MAGENTA_COLOR);
        g2d.setFont(new Font("Monospaced", Font.BOLD, 14));
        g2d.drawString(pol, PLAY_WIDTH / 2
                - g2d.getFontMetrics().stringWidth(pol) / 2, PLAY_HEIGHT - 40);
    }

    // ==================== Input ====================

    /**
     * Routes discrete key presses to the active screen's logic.
     *
     * @param keyCode the pressed key code
     */
    @Override
    protected void onKeyPressed(int keyCode) {
        switch (screen) {
            case MENU:
                handleMenuKey(keyCode);
                break;
            case CONTROLS:
                if (keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_ESCAPE) {
                    screen = Screen.MENU;
                }
                break;
            case GAME:
            default:
                handleGameKey(keyCode);
                break;
        }
    }

    /**
     * Handles navigation and confirmation in the main menu.
     *
     * @param keyCode the pressed key code
     */
    private void handleMenuKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_UP:
                menuSelection = (menuSelection - 1 + MENU_OPTIONS.length)
                        % MENU_OPTIONS.length;
                break;
            case KeyEvent.VK_DOWN:
                menuSelection = (menuSelection + 1) % MENU_OPTIONS.length;
                break;
            case KeyEvent.VK_ENTER:
                if (menuSelection == 0) {
                    startNewGame();
                } else if (menuSelection == 1) {
                    screen = Screen.CONTROLS;
                } else {
                    System.exit(0);
                }
                break;
            default:
                break;
        }
    }

    /**
     * Handles gameplay keys: polarity toggle, pause, restart, menu.
     *
     * @param keyCode the pressed key code
     */
    private void handleGameKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_E:
                model.handlePolarityToggle();
                break;
            case KeyEvent.VK_P:
                model.togglePause();
                break;
            case KeyEvent.VK_ESCAPE:
                screen = Screen.MENU;
                break;
            case KeyEvent.VK_R:
                if (model.getState() == GameModel.GameState.GAME_OVER) {
                    model.resetGame();
                    spawnTimer = 0;
                }
                break;
            default:
                break;
        }
    }

    /**
     * Resets the model and switches to the gameplay screen.
     */
    private void startNewGame() {
        model.resetGame();
        spawnTimer = 0;
        screen = Screen.GAME;
    }

    /**
     * Returns the underlying game model (useful for testing).
     *
     * @return the game model
     */
    public GameModel getModel() {
        return model;
    }
}
