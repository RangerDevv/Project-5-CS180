import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * The playable Ikaruga-style polarity game panel.
 *
 * <p>Extends {@link GamePanel} and drives a {@link GameModel}, implementing
 * a simple screen state machine: main menu, controls screen, gameplay,
 * and game over. The GameModel itself is pure Java; this class is the
 * bridge between Swing input/rendering and the game logic. Rendering
 * uses the pixel-art images from the {@code assets/} folder, loaded and
 * cached through {@link Assets}.</p>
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
 * @version December 4, 2026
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

    /** Color used to signal overdrive mode (powered-up shots, HUD). */
    private static final Color OVERDRIVE_COLOR = new Color(255, 210, 60);

    /** Single color of the energy/overdrive meter fill (turns green on absorb). */
    private static final Color ENERGY_GREEN = new Color(80, 255, 120);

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

    /** RNG used for spawn jitter. */
    private final Random rng;

    /** Frame counter driving the enemy spawn cadence. */
    private int spawnTimer;

    /** Remaining frames of the screen shake effect. */
    private int shakeTimer;

    /** Peak shake magnitude in pixels (decays linearly to 0). */
    private int shakeMagnitude;

    /** Scroll distance (in pixels) driving the parallax star layers. */
    private double scroll;

    /** Maximum enemies allowed on screen at once (grows over time). */
    private static final int MIN_MAX_ENEMIES = 3;

    /** Upper bound for concurrent enemies as difficulty ramps up. */
    private static final int MAX_MAX_ENEMIES = 8;

    /** Number of procedural background stars. */
    private static final int STAR_COUNT = 200;

    /** X positions of background stars. */
    private final float[] starX;
    /** Y positions of background stars. */
    private final float[] starY;
    /** Sizes (radius) of background stars in pixels. */
    private final float[] starSize;
    /** Base brightness (0-1) of each star. */
    private final float[] starBase;
    /** Twinkle phase offset for each star. */
    private final float[] starPhase;
    /** Twinkle speed (radians per scroll unit) for each star. */
    private final float[] starTwinkle;
    /** Parallax scroll speed multiplier for each star. */
    private final float[] starSpeed;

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
        this.scroll = 0;

        // Initialize the procedural star field.
        starX = new float[STAR_COUNT];
        starY = new float[STAR_COUNT];
        starSize = new float[STAR_COUNT];
        starBase = new float[STAR_COUNT];
        starPhase = new float[STAR_COUNT];
        starTwinkle = new float[STAR_COUNT];
        starSpeed = new float[STAR_COUNT];
        for (int i = 0; i < STAR_COUNT; i++) {
            starX[i] = (float) (rng.nextDouble() * PLAY_WIDTH);
            starY[i] = (float) (rng.nextDouble() * PLAY_HEIGHT);
            // Size distribution: mostly tiny, some small, few medium.
            float r = (float) rng.nextDouble();
            if (r < 0.60f) {
                starSize[i] = 1.0f;
            } else if (r < 0.90f) {
                starSize[i] = 1.5f;
            } else {
                starSize[i] = 2.0f + rng.nextFloat();
            }
            starBase[i] = 0.4f + 0.6f * rng.nextFloat();
            starPhase[i] = (float) (rng.nextDouble() * Math.PI * 2);
            starTwinkle[i] = 0.015f + 0.035f * rng.nextFloat();
            // Parallax: larger stars appear closer and scroll faster.
            starSpeed[i] = 0.04f + (starSize[i] / 3.0f) * 0.18f;
        }

        // Pre-warm the asset cache so the first frame has no hitches.
        Assets.get("ship_1.png");
        Assets.get("ship_2.png");
        Assets.get("ship_3.png");
        Assets.get("laser.png");
        Assets.get("flare.png");
        Assets.get("explosion.png");
        Assets.get("meteor.png");
        Assets.get("flaming_meteor.png");
        Assets.get("powerup_icon.png");
        Assets.get("score.png");

        // Override the base 800x600 default with a vertical playfield.
        setPreferredSize(new Dimension(PLAY_WIDTH, PLAY_HEIGHT));
    }

    // ==================== Game loop integration ====================

    /**
     * Per-frame update. Advances the parallax background on every screen,
     * and while gameplay is active handles continuous movement/firing
     * input via polled keys, advances the model, and spawns enemies.
     */
    @Override
    protected void update() {
        // Decay screen shake.
        if (shakeTimer > 0) {
            shakeTimer--;
        }

        // Background scrolls everywhere, including the menus.
        scroll += 1.0;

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

            int livesBefore = model.getPlayer().getLives();
            model.update();
            // Trigger screen shake when the player loses a life.
            if (model.getPlayer().getLives() < livesBefore) {
                shakeTimer = 15;
                shakeMagnitude = 8;
            }
            maybeSpawnEnemies();
        } else {
            model.update(); // ages visual effects even when not playing
        }
    }

    /**
     * Spawns enemies at an interval that slowly tightens over time, up
     * to a concurrent cap that also grows as the run continues. Each
     * enemy is randomized by the model (size, health, speed, polarity,
     * fire rate) and fights back with aimed shots.
     */
    private void maybeSpawnEnemies() {
        // No regular spawning during the boss fight.
        if (model.isBossActive()) {
            return;
        }
        spawnTimer++;
        // Start at every 120 frames, tightening to a floor of 45 frames.
        int interval = Math.max(45, 120 - (spawnTimer / 300));
        // Difficulty ramp: allow more enemies on screen as time passes.
        int maxEnemies = Math.min(MAX_MAX_ENEMIES,
                MIN_MAX_ENEMIES + (spawnTimer / 1800));
        if (spawnTimer % interval == 0
                && model.getEnemies().size() < maxEnemies) {
            model.spawnEnemy();
        }

        // Meteors fall from stage 2 onward, on a separate cadence that
        // also tightens as the stage climbs.
        int stage = model.getStage();
        if (stage >= 1) {
            // Meteor spawn interval: every 200 frames, tightening by 25
            // per stage, floor of 70 frames.
            int meteorInterval = Math.max(70, 200 - stage * 25);
            // Cap concurrent meteors: 2 + stage, max 6.
            int maxMeteors = Math.min(6, 2 + stage);
            if (spawnTimer % meteorInterval == 0
                    && model.getMeteors().size() < maxMeteors) {
                model.spawnMeteor();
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
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Apply screen shake offset if active.
        if (shakeTimer > 0) {
            int progress = shakeTimer; // 15 -> 0
            int mag = (int) (shakeMagnitude * progress / 15.0);
            int ox = rng.nextInt(2 * mag + 1) - mag;
            int oy = rng.nextInt(2 * mag + 1) - mag;
            g2d.translate(ox, oy);
        }

        drawBackground(g2d);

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
     * Draws a procedural star field with parallax scrolling and a
     * gentle per-star twinkle effect.
     *
     * @param g2d the graphics context
     */
    private void drawBackground(Graphics2D g2d) {
        // Solid deep-space base.
        g2d.setColor(new Color(6, 6, 16));
        g2d.fillRect(0, 0, PLAY_WIDTH, PLAY_HEIGHT);

        for (int i = 0; i < STAR_COUNT; i++) {
            // Scroll the star downward with its parallax speed, wrapping.
            float y = (float) ((starY[i] + scroll * starSpeed[i]) % PLAY_HEIGHT);
            if (y < 0) y += PLAY_HEIGHT;

            // Twinkle: oscillate brightness around the base value.
            float twinkle = 0.65f
                    + 0.35f * (float) Math.sin(scroll * starTwinkle[i] + starPhase[i]);
            float brightness = starBase[i] * twinkle;
            int alpha = (int) (255 * brightness);

            // Slight blue-white tint for a natural star look.
            g2d.setColor(new Color(210, 215, 255, alpha));

            float sz = starSize[i];
            g2d.fillOval(
                    (int) (starX[i] - sz / 2f), (int) (y - sz / 2f),
                    (int) sz + 1, (int) sz + 1);
        }
    }

    /**
     * Draws the main menu: title, showcase ship, and selectable options.
     *
     * @param g2d the graphics context
     */
    private void drawMenu(Graphics2D g2d) {
        int cx = PLAY_WIDTH / 2;

        // Title with polarity split coloring.
        g2d.setFont(new Font("Monospaced", Font.BOLD, 52));
        String title = "POLARITY";
        int titleWidth = g2d.getFontMetrics().stringWidth(title);
        g2d.setColor(new Color(MAGENTA_COLOR.getRed(),
                MAGENTA_COLOR.getGreen(), MAGENTA_COLOR.getBlue(), 110));
        g2d.drawString(title, cx - titleWidth / 2 + 3, 223);
        g2d.setColor(CYAN_COLOR);
        g2d.drawString(title, cx - titleWidth / 2, 220);

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 16));
        g2d.setColor(UI_TEXT_COLOR);
        String subtitle = "SHOOT!  DODGE!  GET HIT!";
        int subWidth = g2d.getFontMetrics().stringWidth(subtitle);
        g2d.drawString(subtitle, cx - subWidth / 2, 258);

        // Showcase: cycle through the three ship sprites with a pulsing
        // engine-glow flare behind the active one.
        String[] showcase = {"ship_1.png", "ship_2.png", "ship_3.png"};
        BufferedImage ship = Assets.get(
                showcase[(int) (scroll / 90) % showcase.length]);
        BufferedImage glow = Assets.tintedScaled("flare.png", CYAN_COLOR,
                0.65f, 140, 140);
        double pulse = 0.55 + 0.2 * Math.sin(scroll * 0.06);
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, (float) pulse));
        g2d.drawImage(glow, cx - 70, 326, null);
        g2d.setComposite(old);
        g2d.drawImage(ship, cx - 32, 302, 64, 64, null);

        // Goal statement so the player knows the win condition up front.
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 13));
        g2d.setColor(new Color(170, 175, 195));
        String goal = "GOAL: Absorb matching bullets, survive the waves, and";
        int goalWidth = g2d.getFontMetrics().stringWidth(goal);
        g2d.drawString(goal, cx - goalWidth / 2, 392);
        String goal2 = "defeat the BOSS to win.";
        int goal2Width = g2d.getFontMetrics().stringWidth(goal2);
        g2d.drawString(goal2, cx - goal2Width / 2, 410);

        // Menu options with cursor.
        g2d.setFont(new Font("Monospaced", Font.BOLD, 26));
        for (int i = 0; i < MENU_OPTIONS.length; i++) {
            int y = 450 + i * 50;
            String option = MENU_OPTIONS[i];
            int optionWidth = g2d.getFontMetrics().stringWidth(option);
            int x = cx - optionWidth / 2;

            if (i == menuSelection) {
                g2d.setColor(CYAN_COLOR);
                g2d.drawString("> " + option + " <",
                        cx - (optionWidth + 60) / 2, y);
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
            "N            Skip to next stage",
            "B            Skip to boss",
            "ESCAPE       Back to menu",
            "R            Restart (game over)",
            "",
            "Same-color bullets are ABSORBED.",
            "Opposite-color bullets deal DAMAGE.",
            "",
            "Fill ENERGY for OVERDRIVE: faster,",
            "stronger shots! Catch the green SHIELD",
            "pickup to block one hit.",
            "Enemies have HP bars - destroy them!"
        };
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 18));
        int y = 190;
        for (String line : lines) {
            int lineWidth = g2d.getFontMetrics().stringWidth(line);
            if (line.contains("ABSORBED")) {
                g2d.setColor(CYAN_COLOR);
            } else if (line.contains("DAMAGE")) {
                g2d.setColor(MAGENTA_COLOR);
            } else if (line.contains("SHIELD")) {
                g2d.setColor(new Color(100, 255, 150));
            } else {
                g2d.setColor(UI_TEXT_COLOR);
            }
            g2d.drawString(line, cx - lineWidth / 2, y);
            y += 32;
        }

        // Legend: cyan and magenta enemy meteors with matching flares.
        g2d.drawImage(Assets.tintedScaled("meteor.png", CYAN_COLOR,
                0.45f, 28, 28), cx - 130, y + 6, null);
        g2d.drawImage(Assets.tintedScaled("flare.png", CYAN_COLOR,
                0.9f, 14, 14), cx - 60, y + 13, null);
        g2d.drawImage(Assets.tintedScaled("flaming_meteor.png",
                MAGENTA_COLOR, 0.45f, 28, 28), cx + 60, y + 6, null);
        g2d.drawImage(Assets.tintedScaled("flare.png", MAGENTA_COLOR,
                0.9f, 14, 14), cx + 120, y + 13, null);

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g2d.setColor(new Color(150, 150, 160));
        String back = "Press ENTER or ESCAPE to go back";
        int backWidth = g2d.getFontMetrics().stringWidth(back);
        g2d.drawString(back, cx - backWidth / 2, PLAY_HEIGHT - 60);
    }

    /**
     * Draws the gameplay: enemies, bullets, the player ship, and
     * transient explosion/absorb effects.
     *
     * @param g2d the graphics context
     */
    private void drawGame(Graphics2D g2d) {
        Player p = model.getPlayer();

        // Enemies: rotating polarity meteors with health bars.
        for (GameModel.Enemy e : model.getEnemies()) {
            int ecx = (int) Math.round(e.getX());
            int ecy = (int) Math.round(e.getY());
            int er = e.getRadius();
            boolean cyan = e.getPolarity() == Polarity.CYAN;

            Color enemyColor = cyan ? CYAN_COLOR : MAGENTA_COLOR;
            String sprite = cyan ? "meteor.png" : "flaming_meteor.png";
            BufferedImage img = Assets.tintedScaled(sprite,
                    enemyColor, 0.6f, 56, 56);

            // The meteor art is dark, so it gets a soft polarity halo
            // behind it and an additive core glow on top, making the
            // rocky texture read as an energized asteroid.
            BufferedImage glow = Assets.tintedScaled("flare.png",
                    enemyColor, 0.9f, 48, 48);
            Composite old = g2d.getComposite();
            double haloPulse = 0.6 + 0.25 * Math.sin(scroll * 0.1 + e.getY());
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) haloPulse));
            int haloSize = er * 3;
            g2d.drawImage(glow, ecx - haloSize / 2, ecy - haloSize / 2,
                    haloSize, haloSize, null);
            g2d.setComposite(old);

            // Slow tumble, phase-shifted per enemy so they don't sync.
            double angle = 0.04 * scroll + e.getX() * 0.1;
            AffineTransform xform = g2d.getTransform();
            g2d.rotate(angle, ecx, ecy);
            g2d.drawImage(img, ecx - er, ecy - er, 2 * er, 2 * er, null);
            g2d.setTransform(xform);

            // Bright energized core over the rock center.
            int coreSize = (int) (er * 1.3);
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, 0.85f));
            g2d.drawImage(glow, ecx - coreSize / 2, ecy - coreSize / 2,
                    coreSize, coreSize, null);
            g2d.setComposite(old);

            // Health bar above the enemy.
            int hbWidth = er * 2;
            int hbHeight = 4;
            int hbX = ecx - er;
            int hbY = ecy - er - 10;
            g2d.setColor(new Color(0, 0, 0, 140));
            g2d.fillRect(hbX - 1, hbY - 1, hbWidth + 2, hbHeight + 2);
            double hpFrac = (double) e.getHealth() / e.getMaxHealth();
            g2d.setColor(new Color(60, 60, 70));
            g2d.fillRect(hbX, hbY, hbWidth, hbHeight);
            int filledHp = (int) Math.round(hpFrac * hbWidth);
            g2d.setColor(hpFrac > 0.5 ? new Color(80, 255, 120)
                    : (hpFrac > 0.25 ? new Color(255, 210, 80)
                            : new Color(255, 90, 90)));
            g2d.fillRect(hbX, hbY, filledHp, hbHeight);
        }

        // Player bullets: polarity-tinted laser bolts. Overdrive bolts
        // (extra damage) are drawn larger, gold-tinted, with a glow.
        BufferedImage laserCyan =
                Assets.tinted("laser.png", CYAN_COLOR, 0.7f);
        BufferedImage laserMagenta =
                Assets.tinted("laser.png", MAGENTA_COLOR, 0.7f);
        BufferedImage laserOverdrive =
                Assets.tinted("laser.png", OVERDRIVE_COLOR, 0.95f);
        BufferedImage odGlow = Assets.tintedScaled("flare.png",
                OVERDRIVE_COLOR, 0.8f, 20, 20);
        for (GameModel.Bullet b : model.getPlayerBullets()) {
            int cx = (int) Math.round(b.getX());
            int cy = (int) Math.round(b.getY());
            boolean overdrive =
                    b.getDamage() > GameModel.PLAYER_BULLET_DAMAGE;
            if (overdrive) {
                Composite old = g2d.getComposite();
                g2d.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER,
                        (float) (0.6 + 0.25 * Math.sin(scroll * 0.5))));
                g2d.drawImage(odGlow, cx - 10, cy - 10, null);
                g2d.setComposite(old);
                g2d.drawImage(laserOverdrive, cx - 7, cy - 13, 14, 26, null);
            } else {
                BufferedImage img = (b.getPolarity() == Polarity.CYAN)
                        ? laserCyan : laserMagenta;
                g2d.drawImage(img, cx - img.getWidth() / 2,
                        cy - img.getHeight() / 2, 10, 16, null);
            }
        }

        // Enemy bullets: glowing polarity flares.
        BufferedImage flareCyan =
                Assets.tintedScaled("flare.png", CYAN_COLOR, 0.85f, 16, 16);
        BufferedImage flareMagenta =
                Assets.tintedScaled("flare.png", MAGENTA_COLOR, 0.85f, 16, 16);
        for (GameModel.Bullet b : model.getEnemyBullets()) {
            int cx = (int) Math.round(b.getX());
            int cy = (int) Math.round(b.getY());
            int d = (b.getPolarity() == Polarity.CYAN) ? 0 : 1;
            BufferedImage img = (d == 0) ? flareCyan : flareMagenta;
            g2d.drawImage(img, cx - 8, cy - 8, null);
        }

        // Neutral meteors: rocky, no polarity glow, any color can shoot them.
        for (GameModel.Meteor m : model.getMeteors()) {
            int mcx = (int) Math.round(m.getX());
            int mcy = (int) Math.round(m.getY());
            int mr = m.getRadius();

            // Slow tumble, phase-shifted per meteor.
            double angle = 0.06 * scroll + m.getX() * 0.12;
            AffineTransform xform = g2d.getTransform();
            g2d.rotate(angle, mcx, mcy);
            // Untinted meteor art (it has no polarity color).
            g2d.drawImage(Assets.get("meteor.png"),
                    mcx - mr, mcy - mr, 2 * mr, 2 * mr, null);
            g2d.setTransform(xform);

            // Health bar above the meteor.
            int hbWidth = mr * 2;
            int hbHeight = 3;
            int hbX = mcx - mr;
            int hbY = mcy - mr - 8;
            g2d.setColor(new Color(0, 0, 0, 140));
            g2d.fillRect(hbX - 1, hbY - 1, hbWidth + 2, hbHeight + 2);
            double hpFrac = (double) m.getHealth() / m.getMaxHealth();
            g2d.setColor(new Color(60, 60, 70));
            g2d.fillRect(hbX, hbY, hbWidth, hbHeight);
            int filledHp = (int) Math.round(hpFrac * hbWidth);
            g2d.setColor(hpFrac > 0.5 ? new Color(80, 255, 120)
                    : (hpFrac > 0.25 ? new Color(255, 210, 80)
                            : new Color(255, 90, 90)));
            g2d.fillRect(hbX, hbY, filledHp, hbHeight);
        }

        // Shield pickups: a green powerup icon with a soft pulse.
        for (GameModel.ShieldPickup sp : model.getShieldPickups()) {
            int scx = (int) Math.round(sp.getX());
            int scy = (int) Math.round(sp.getY());
            int sr = sp.getRadius();
            Composite old = g2d.getComposite();
            double spPulse = 0.55 + 0.35 * Math.sin(scroll * 0.25);
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) spPulse));
            BufferedImage spGlow = Assets.tintedScaled("flare.png",
                    new Color(90, 255, 150), 0.8f, sr * 3, sr * 3);
            g2d.drawImage(spGlow, scx - sr * 3 / 2, scy - sr * 3 / 2, null);
            g2d.setComposite(old);
            g2d.drawImage(Assets.get("powerup_icon.png"),
                    scx - sr, scy - sr, sr * 2, sr * 2, null);
        }

        // Final boss: large dual-polarity orb with a health bar.
        GameModel.Boss boss = model.getBoss();
        if (boss != null && !boss.isDestroyed()) {
            int bcx = (int) Math.round(boss.getX());
            int bcy = (int) Math.round(boss.getY());
            int br = boss.getRadius();

            // Pulsing dual halo: cyan outer, magenta inner.
            Composite old = g2d.getComposite();
            double pulse = 0.5 + 0.3 * Math.sin(scroll * 0.08);
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) (0.4 + 0.3 * pulse)));
            BufferedImage outerGlow = Assets.tintedScaled("flare.png",
                    CYAN_COLOR, 0.8f, br * 3, br * 3);
            g2d.drawImage(outerGlow, bcx - br * 3 / 2, bcy - br * 3 / 2, null);
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) (0.4 + 0.3 * pulse)));
            BufferedImage innerGlow = Assets.tintedScaled("flare.png",
                    MAGENTA_COLOR, 0.8f, br * 2, br * 2);
            g2d.drawImage(innerGlow, bcx - br, bcy - br, null);
            g2d.setComposite(old);

            // Rotating boss body: use the flaming meteor as the core art.
            double angle = 0.02 * scroll;
            AffineTransform xform = g2d.getTransform();
            g2d.rotate(angle, bcx, bcy);
            BufferedImage bossSprite = Assets.tintedScaled(
                    "flaming_meteor.png", OVERDRIVE_COLOR, 0.5f,
                    br * 2, br * 2);
            g2d.drawImage(bossSprite, bcx - br, bcy - br, 2 * br, 2 * br, null);
            g2d.setTransform(xform);

            // Bright core.
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, 0.85f));
            BufferedImage core = Assets.tintedScaled("flare.png",
                    OVERDRIVE_COLOR, 0.9f, br, br);
            g2d.drawImage(core, bcx - br / 2, bcy - br / 2, null);
            g2d.setComposite(old);

            // Boss health bar (wider than enemy bars).
            int hbWidth = br * 2;
            int hbHeight = 6;
            int hbX = bcx - br;
            int hbY = bcy - br - 14;
            g2d.setColor(new Color(0, 0, 0, 160));
            g2d.fillRect(hbX - 2, hbY - 2, hbWidth + 4, hbHeight + 4);
            double hpFrac = (double) boss.getHealth() / boss.getMaxHealth();
            g2d.setColor(new Color(40, 40, 50));
            g2d.fillRect(hbX, hbY, hbWidth, hbHeight);
            int filledHp = (int) Math.round(hpFrac * hbWidth);
            g2d.setColor(hpFrac > 0.5 ? new Color(80, 255, 120)
                    : (hpFrac > 0.25 ? new Color(255, 210, 80)
                            : new Color(255, 90, 90)));
            g2d.fillRect(hbX, hbY, filledHp, hbHeight);

            // "BOSS" label above the health bar.
            g2d.setFont(new Font("Monospaced", Font.BOLD, 14));
            String label = "★ BOSS ★";
            int labelW = g2d.getFontMetrics().stringWidth(label);
            g2d.setColor(OVERDRIVE_COLOR);
            g2d.drawString(label, bcx - labelW / 2, hbY - 6);
        }

        // Transient visual effects (explosions and absorb flashes).
        BufferedImage explosion = Assets.get("explosion.png");
        for (GameModel.Effect e : model.getEffects()) {
            double t = e.getProgress();
            Composite old = g2d.getComposite();
            if (e.getKind() == GameModel.EffectKind.EXPLOSION) {
                int size = (int) (e.getRadius() * 2.2 * (0.9 + t * 0.8));
                g2d.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, (float) (1.0 - t)));
                g2d.drawImage(explosion,
                        (int) Math.round(e.getX()) - size / 2,
                        (int) Math.round(e.getY()) - size / 2,
                        size, size, null);
            } else {
                Color tint = polarityColor(e.getPolarity());
                int size = (int) (e.getRadius() * (0.8 + t * 1.4));
                BufferedImage flash = Assets.tintedScaled("flare.png",
                        tint, 0.9f, 32, 32);
                g2d.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, (float) (0.9 - t * 0.9)));
                g2d.drawImage(flash,
                        (int) Math.round(e.getX()) - size / 2,
                        (int) Math.round(e.getY()) - size / 2,
                        size, size, null);
            }
            g2d.setComposite(old);
        }

        // Player ship: the dart sprite tinted by active polarity,
        // with a flickering engine flare beneath it.
        // Two-frame animation: the sprite alternates between ship_1 and
        // ship_2 every 8 frames so the hull visibly changes while in play.
        Color playerColor = polarityColor(p.getActivePolarity());
        String shipFrame = ((int) (scroll / 8) % 2 == 0)
                ? "ship_1.png" : "ship_2.png";
        BufferedImage ship = Assets.tinted(shipFrame, playerColor, 0.5f);
        int px = p.getX();
        int py = p.getY();
        int pw = p.getWidth();
        int ph = p.getHeight();

        BufferedImage engine = Assets.tintedScaled("flare.png",
                playerColor, 0.8f, 12, 12);
        double flicker = 0.5 + 0.3 * Math.sin(scroll * 0.7);
        Composite old = g2d.getComposite();

        // Overdrive aura: pulsing gold corona behind the ship.
        if (p.isOverdrive()) {
            BufferedImage aura = Assets.tintedScaled("flare.png",
                    OVERDRIVE_COLOR, 0.9f, 72, 72);
            double auraPulse = 0.45 + 0.3 * Math.sin(scroll * 0.35);
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) auraPulse));
            g2d.drawImage(aura, px + pw / 2 - 36, py + ph / 2 - 36, null);
        }

        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, (float) flicker));
        g2d.drawImage(engine, px + pw / 2 - 6, py + ph - 4, null);
        g2d.setComposite(old);

        g2d.drawImage(ship, px, py, pw, ph, null);

        // Active shield bubble: a translucent green ring around the ship.
        if (p.isShielded()) {
            int sr = Math.max(pw, ph) / 2 + 10;
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, 0.35f));
            g2d.setColor(new Color(90, 255, 150));
            g2d.fillOval(px + pw / 2 - sr, py + ph / 2 - sr, sr * 2, sr * 2);
            g2d.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, 0.9f));
            g2d.setStroke(new java.awt.BasicStroke(2f));
            g2d.drawOval(px + pw / 2 - sr, py + ph / 2 - sr, sr * 2, sr * 2);
            g2d.setStroke(new java.awt.BasicStroke(1f));
        }

        // Pause / game over / win overlays.
        if (model.getState() == GameModel.GameState.PAUSED) {
            drawOverlay(g2d, "PAUSED", "Press P to resume, ESC for menu");
        } else if (model.getState() == GameModel.GameState.GAME_OVER) {
            drawGameOver(g2d);
        } else if (model.getState() == GameModel.GameState.WIN) {
            drawWin(g2d);
        }
    }

    /**
     * Draws the game-over overlay: a dimmed screen with a wrecked hull
     * sprite, the title, and the restart hint.
     *
     * @param g2d the graphics context
     */
    private void drawGameOver(Graphics2D g2d) {
        drawOverlay(g2d, "GAME OVER",
                "Press R to restart, ESC for menu");
        int cx = PLAY_WIDTH / 2;
        int wreckX = cx;
        int wreckY = PLAY_HEIGHT / 2 - 120;
        // Lingering burning-hull flare behind the wreck.
        BufferedImage ember = Assets.tintedScaled("flaming_meteor.png",
                new Color(255, 140, 60), 0.6f, 48, 48);
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER,
                (float) (0.4 + 0.2 * Math.sin(scroll * 0.12))));
        g2d.drawImage(ember, wreckX - 8, wreckY - 8, null);
        // Tilted, faded wrecked hull.
        AffineTransform xform = g2d.getTransform();
        g2d.rotate(Math.toRadians(-18), wreckX, wreckY + 24);
        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, 0.75f));
        g2d.drawImage(Assets.get("ship_3.png"), wreckX - 40, wreckY - 16,
                80, 80, null);
        g2d.setTransform(xform);
        g2d.setComposite(old);
    }

    /**
     * Draws the victory overlay: a dimmed screen with a triumphant ship,
     * the "YOU WIN!" title, the final score, and restart hints.
     *
     * @param g2d the graphics context
     */
    private void drawWin(Graphics2D g2d) {
        drawOverlay(g2d, "YOU WIN!",
                "Press R to play again, ESC for menu");

        int cx = PLAY_WIDTH / 2;
        int cy = PLAY_HEIGHT / 2 - 100;

        // Triumphant ship with a golden aura.
        Composite old = g2d.getComposite();
        double pulse = 0.5 + 0.3 * Math.sin(scroll * 0.15);
        BufferedImage aura = Assets.tintedScaled("flare.png",
                OVERDRIVE_COLOR, 0.9f, 120, 120);
        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, (float) (0.3 + 0.3 * pulse)));
        g2d.drawImage(aura, cx - 60, cy - 60, null);
        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, 0.95f));
        BufferedImage ship = Assets.tinted("ship_2.png",
                CYAN_COLOR, 0.5f);
        g2d.drawImage(ship, cx - 32, cy - 32, 64, 64, null);
        g2d.setComposite(old);

        // Final score.
        g2d.setFont(new Font("Monospaced", Font.BOLD, 24));
        String scoreText = "SCORE: " + model.getScore();
        int scoreWidth = g2d.getFontMetrics().stringWidth(scoreText);
        g2d.setColor(OVERDRIVE_COLOR);
        g2d.drawString(scoreText, cx - scoreWidth / 2, cy + 70);

        // Celebration sparkles around the ship.
        for (int i = 0; i < 8; i++) {
            double angle = (Math.PI * 2 / 8) * i + scroll * 0.05;
            double dist = 50 + 10 * Math.sin(scroll * 0.2 + i);
            int sx = (int) (cx + Math.cos(angle) * dist);
            int sy = (int) (cy + Math.sin(angle) * dist);
            Color sparkleColor = (i % 2 == 0) ? CYAN_COLOR : MAGENTA_COLOR;
            g2d.setColor(new Color(
                    sparkleColor.getRed(), sparkleColor.getGreen(),
                    sparkleColor.getBlue(),
                    (int) (150 + 100 * Math.sin(scroll * 0.3 + i))));
            g2d.fillOval(sx - 3, sy - 3, 6, 6);
        }
    }

    /**
     * Returns the render color for a polarity.
     *
     * @param polarity the polarity (may be {@code null})
     * @return the matching color, defaulting to white
     */
    private static Color polarityColor(Polarity polarity) {
        if (polarity == Polarity.CYAN) {
            return CYAN_COLOR;
        }
        if (polarity == Polarity.MAGENTA) {
            return MAGENTA_COLOR;
        }
        return UI_TEXT_COLOR;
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
     * Draws the HUD: a framed score panel, ship-icon lives, the
     * absorbed energy meter, and the current polarity indicator.
     *
     * @param g2d the graphics context
     */
    private void drawHud(Graphics2D g2d) {
        Player p = model.getPlayer();

        // Score panel (top right): the score.png frame behind the number.
        BufferedImage frame = Assets.get("score.png");
        String scoreText = String.valueOf(model.getScore());
        g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
        int textWidth = g2d.getFontMetrics().stringWidth(scoreText);
        int frameW = Math.max(64, textWidth + 34);
        int frameX = PLAY_WIDTH - frameW - 8;
        int frameY = 8;
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(frame, frameX, frameY, frameW, 26, null);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2d.setColor(UI_TEXT_COLOR);
        g2d.drawString(scoreText,
                frameX + (frameW - textWidth) / 2, frameY + 18);

        // Lives as ship icons (top left, after the FPS line at y=16).
        BufferedImage lifeShip = Assets.get("ship_1.png");
        int livesCount = p.getLives();
        // Dark backdrop for contrast against the starfield.
        g2d.setColor(new Color(0, 0, 0, 140));
        g2d.fillRoundRect(6, 30, livesCount * 20 + 4, 24, 6, 6);
        for (int i = 0; i < livesCount; i++) {
            int ix = 12 + i * 20;
            int iy = 34;
            g2d.drawImage(lifeShip, ix, iy, 16, 16, null);
        }

        // Stage indicator (top center): shows the current difficulty stage.
        String stageText = "STAGE " + (model.getStage() + 1);
        g2d.setFont(new Font("Monospaced", Font.BOLD, 14));
        int stageWidth = g2d.getFontMetrics().stringWidth(stageText);
        int stageX = PLAY_WIDTH / 2 - stageWidth / 2;
        g2d.setColor(UI_TEXT_COLOR);
        g2d.drawString(stageText, stageX, 24);

        // Energy meter (bottom) with a powerup icon label.
        BufferedImage powerIcon = Assets.get("powerup_icon.png");
        int iconSize = 16;
        int barWidth = PLAY_WIDTH - 20 - iconSize - 6;
        int barHeight = 12;
        int barX = 10 + iconSize + 6;
        int barY = PLAY_HEIGHT - 26;
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(powerIcon, 10, barY - 2, iconSize, iconSize, null);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        g2d.setColor(new Color(0, 0, 0, 140));
        g2d.fillRect(barX - 1, barY - 1, barWidth + 2, barHeight + 2);
        g2d.setColor(new Color(60, 60, 70));
        g2d.fillRect(barX, barY, barWidth, barHeight);
        int filled;
        String energyLabel;
        // The meter is a single green color (it fills/tints green once
        // anything is absorbed) to avoid polarity/overdrive color confusion.
        BufferedImage energyFill = Assets.tintedScaled("flare.png",
                ENERGY_GREEN, 0.85f, 16, 16);
        if (p.isOverdrive()) {
            // While overdrive runs, the meter drains down as a timer.
            filled = (int) ((double) p.getOverdriveTimer()
                    / Player.OVERDRIVE_DURATION * barWidth);
            energyLabel = "OVERDRIVE!";
        } else {
            filled = (int) ((double) p.getAbsorbedEnergy()
                    / Player.MAX_ABSORBED_ENERGY * barWidth);
            energyLabel = "ENERGY " + p.getAbsorbedEnergy()
                    + "/" + Player.MAX_ABSORBED_ENERGY;
        }
        g2d.drawImage(energyFill, barX, barY,
                Math.max(0, filled), barHeight, null);

        g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
        if (p.isOverdrive()) {
            // Pulsing green label while powered up.
            double pulse = 0.6 + 0.4 * Math.sin(scroll * 0.3);
            g2d.setColor(new Color(ENERGY_GREEN.getRed(),
                    ENERGY_GREEN.getGreen(), ENERGY_GREEN.getBlue(),
                    (int) (255 * pulse)));
        } else {
            g2d.setColor(UI_TEXT_COLOR);
        }
        g2d.drawString(energyLabel, barX + 2, barY - 5);

        // Current polarity indicator with a glowing orb.
        Color polColor = polarityColor(p.getActivePolarity());
        String pol = "POLARITY: " + p.getActivePolarity();
        g2d.setFont(new Font("Monospaced", Font.BOLD, 14));
        int polWidth = g2d.getFontMetrics().stringWidth(pol);
        int polX = PLAY_WIDTH / 2 - (polWidth + 22) / 2;
        int polY = PLAY_HEIGHT - 44;
        BufferedImage orb = Assets.tintedScaled("flare.png",
                polColor, 0.85f, 16, 16);
        double orbPulse = 0.6 + 0.25 * Math.sin(scroll * 0.15);
        Composite orbOld = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, (float) orbPulse));
        g2d.drawImage(orb, polX, polY - 12, null);
        g2d.setComposite(orbOld);
        g2d.setColor(polColor);
        g2d.drawString(pol, polX + 22, polY);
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
                if (model.getState() == GameModel.GameState.GAME_OVER
                        || model.getState() == GameModel.GameState.WIN) {
                    model.resetGame();
                    spawnTimer = 0;
                }
                break;
            case KeyEvent.VK_N:
                // Skip to the next stage (and on to the boss) so the full
                // game can be seen quickly. Only while playing.
                if (model.getState() == GameModel.GameState.PLAYING
                        && !model.isBossActive()) {
                    model.advanceStage();
                }
                break;
            case KeyEvent.VK_B:
                // Skip straight to the final boss / win condition.
                if (model.getState() == GameModel.GameState.PLAYING
                        && !model.isBossActive()) {
                    model.skipToBoss();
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
