import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java game model for an Ikaruga-style vertical shoot 'em up.
 * Contains no references to java.awt or javax.swing — all rendering
 * and input handling is managed externally.
 *
 * <p>Gameplay mechanics:</p>
 * <ul>
 *   <li>The player toggles polarity between CYAN and MAGENTA (key: E)</li>
 *   <li>Bullets matching the player's polarity are absorbed (adding energy)</li>
 *   <li>Bullets of the opposite polarity deal damage</li>
 *   <li>The player shoots bullets (key: SPACE)</li>
 *   <li>Playable boundary is 600 wide by 800 tall</li>
 * </ul>
 *
 * @author Purdue CS
 * @version December 3, 2026
 */
public class GameModel {

    /** Key code for the E key used to toggle polarity. */
    public static final int KEY_POLARITY_TOGGLE = 'E';

    /** Key code for the Space key used to shoot. */
    public static final int KEY_SHOOT = ' ';

    /** Horizontal speed of the player in pixels per update. */
    public static final int PLAYER_SPEED = 5;

    /** Vertical speed of the player in pixels per update. */
    public static final int PLAYER_SPEED_Y = 5;

    /** Vertical speed of player bullets (upward per update). */
    public static final int PLAYER_BULLET_SPEED = -10;

    /** Vertical speed of enemy bullets (downward per update). */
    public static final int ENEMY_BULLET_SPEED = 5;

    /** Radius of player bullets. */
    public static final int PLAYER_BULLET_RADIUS = 4;

    /** Radius of enemy bullets. */
    public static final int ENEMY_BULLET_RADIUS = 6;

    /** Energy gained per absorbed bullet. */
    public static final int ENERGY_PER_ABSORPTION = 10;

    /** Score gained per absorbed bullet. */
    public static final int ABSORB_SCORE = 50;

    /** Score gained when a player bullet destroys an enemy bullet. */
    public static final int BULLET_KILL_SCORE = 25;

    /** Minimum frames between player shots (cooldown). */
    public static final int SHOOT_COOLDOWN = 8;

    /** Game states. */
    public enum GameState {
        /** Game is running and accepting input. */
        PLAYING,
        /** Game is paused. */
        PAUSED,
        /** Game has ended (player out of lives). */
        GAME_OVER
    }

    /** The player entity. */
    private final Player player;

    /** List of active player bullets. */
    private final List<Bullet> playerBullets;

    /** List of active enemy bullets. */
    private final List<Bullet> enemyBullets;

    /** Current game state. */
    private GameState state;

    /** Current score. */
    private int score;

    /** Frame counter for cooldown tracking. */
    private int frameCount;

    /**
     * Creates a new GameModel with a default player and initializes all game state.
     */
    public GameModel() {
        this.player = new Player();
        this.playerBullets = new ArrayList<>();
        this.enemyBullets = new ArrayList<>();
        this.state = GameState.PLAYING;
        this.score = 0;
        this.frameCount = 0;
    }

    // --- Getters ---

    /**
     * Returns the player entity.
     *
     * @return the player
     */
    public Player getPlayer() {
        return player;
    }

    /**
     * Returns the list of active player bullets.
     *
     * @return player bullets
     */
    public List<Bullet> getPlayerBullets() {
        return playerBullets;
    }

    /**
     * Returns the list of active enemy bullets.
     *
     * @return enemy bullets
     */
    public List<Bullet> getEnemyBullets() {
        return enemyBullets;
    }

    /**
     * Returns the current game state.
     *
     * @return the state
     */
    public GameState getState() {
        return state;
    }

    /**
     * Returns the current score.
     *
     * @return the score
     */
    public int getScore() {
        return score;
    }

    // --- Input Methods ---

    /**
     * Handles the polarity toggle input (E key).
     * Toggles the player's active polarity between CYAN and MAGENTA.
     */
    public void handlePolarityToggle() {
        if (state == GameState.PLAYING) {
            player.togglePolarity();
        }
    }

    /**
     * Handles the shoot input (SPACE key).
     * Fires a player bullet from the center of the ship if cooldown has elapsed.
     */
    public void handleShoot() {
        if (state != GameState.PLAYING) {
            return;
        }
        if (frameCount % SHOOT_COOLDOWN == 0) {
            int bulletX = player.getX() + player.getWidth() / 2;
            int bulletY = player.getY();
            playerBullets.add(new Bullet(bulletX, bulletY, 0, PLAYER_BULLET_SPEED,
                    PLAYER_BULLET_RADIUS, player.getActivePolarity(), true));
        }
    }

    /**
     * Handles movement input.
     *
     * @param dx horizontal direction (-1 left, 0 none, 1 right)
     * @param dy vertical direction (-1 up, 0 none, 1 down)
     */
    public void handleMovement(int dx, int dy) {
        if (state != GameState.PLAYING) {
            return;
        }
        player.move(dx * PLAYER_SPEED, dy * PLAYER_SPEED_Y);
    }

    // --- Update ---

    /**
     * Advances the game by one tick. Updates bullet positions,
     * checks collisions, and removes off-screen entities.
     */
    public void update() {
        frameCount++;

        if (state != GameState.PLAYING) {
            return;
        }

        updatePlayerBullets();
        updateEnemyBullets();
        resolveBulletCrossfire();
        checkCollisions();
        cleanupBullets();

        if (!player.isAlive()) {
            state = GameState.GAME_OVER;
        }
    }

    /**
     * Advances each player bullet by its velocity for one tick.
     */
    private void updatePlayerBullets() {
        for (Bullet bullet : playerBullets) {
            bullet.setX(bullet.getX() + bullet.getVx());
            bullet.setY(bullet.getY() + bullet.getVy());
        }
    }

    /**
     * Advances each enemy bullet by its velocity for one tick.
     */
    private void updateEnemyBullets() {
        for (Bullet bullet : enemyBullets) {
            bullet.setX(bullet.getX() + bullet.getVx());
            bullet.setY(bullet.getY() + bullet.getVy());
        }
    }

    /**
     * Resolves collisions between player bullets and enemy bullets.
     * When a player bullet strikes an enemy bullet, both are destroyed
     * and the player is awarded score. This is what lets the player's
     * shots "kill" incoming enemy fire.
     */
    private void resolveBulletCrossfire() {
        List<Bullet> deadPlayer = new ArrayList<>();
        List<Bullet> deadEnemy = new ArrayList<>();

        for (Bullet pb : playerBullets) {
            for (Bullet eb : enemyBullets) {
                if (deadEnemy.contains(eb)) {
                    continue;
                }
                if (circlesIntersect(pb, eb)) {
                    deadPlayer.add(pb);
                    deadEnemy.add(eb);
                    score += BULLET_KILL_SCORE;
                    break; // player bullet is spent on this hit
                }
            }
        }

        playerBullets.removeAll(deadPlayer);
        enemyBullets.removeAll(deadEnemy);
    }

    /**
     * Tests whether two circular bullets overlap.
     *
     * @param a the first bullet
     * @param b the second bullet
     * @return true if their circles intersect
     */
    private static boolean circlesIntersect(Bullet a, Bullet b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double radii = a.getRadius() + b.getRadius();
        return dx * dx + dy * dy <= radii * radii;
    }

    /**
     * Checks collisions between enemy bullets and the player.
     * Matching polarity = absorb (add energy capped at max, add score);
     * opposite polarity = lose one life.
     */
    private void checkCollisions() {
        List<Bullet> toRemove = new ArrayList<>();

        for (Bullet bullet : enemyBullets) {
            if (intersectsPlayer(bullet)) {
                if (bullet.getPolarity() == player.getActivePolarity()) {
                    // Same polarity: absorb the bullet
                    player.absorbEnergy(ENERGY_PER_ABSORPTION);
                    score += ABSORB_SCORE;
                } else {
                    // Opposite polarity: take damage
                    player.takeDamage();
                }
                toRemove.add(bullet);
            }
        }

        enemyBullets.removeAll(toRemove);
    }

    /**
     * Checks if a bullet intersects with the player's hitbox.
     * The bullet is treated as a circle centered at {@code (x, y)} with
     * {@code radius}, tested against the player's axis-aligned rectangle.
     *
     * @param bullet the bullet to test
     * @return true if collision detected
     */
    private boolean intersectsPlayer(Bullet bullet) {
        double nearestX = clampToRange(bullet.getX(),
                player.getX(), player.getX() + player.getWidth());
        double nearestY = clampToRange(bullet.getY(),
                player.getY(), player.getY() + player.getHeight());
        double dx = bullet.getX() - nearestX;
        double dy = bullet.getY() - nearestY;
        return dx * dx + dy * dy <= (double) bullet.getRadius() * bullet.getRadius();
    }

    /**
     * Clamps a value to the inclusive range {@code [min, max]}.
     *
     * @param value the value to clamp
     * @param min   the lower bound
     * @param max   the upper bound
     * @return the clamped value
     */
    private static double clampToRange(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Removes bullets that have gone off-screen.
     */
    private void cleanupBullets() {
        playerBullets.removeIf(b -> b.getY() + b.getRadius() < 0);
        enemyBullets.removeIf(b -> b.getY() - b.getRadius() > Player.BOUNDARY_HEIGHT);
    }

    // --- Enemy Spawning ---

    /**
     * Spawns an enemy bullet at the given position with the given polarity.
     * Intended to be called by the game controller or enemy AI.
     *
     * @param x        the x spawn position (center)
     * @param y        the y spawn position (center)
     * @param polarity the polarity of the bullet
     */
    public void spawnEnemyBullet(int x, int y, Polarity polarity) {
        enemyBullets.add(new Bullet(x, y, 0, ENEMY_BULLET_SPEED,
                ENEMY_BULLET_RADIUS, polarity, false));
    }

    // --- Game Control ---

    /**
     * Pauses or resumes the game.
     */
    public void togglePause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
        } else if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
        }
    }

    /**
     * Resets the game to its initial state.
     */
    public void resetGame() {
        player.setX((Player.BOUNDARY_WIDTH - player.getWidth()) / 2);
        player.setY(Player.BOUNDARY_HEIGHT - player.getHeight() - 50);
        player.setActivePolarity(Polarity.CYAN);
        player.setAbsorbedEnergy(0);
        playerBullets.clear();
        enemyBullets.clear();
        state = GameState.PLAYING;
        score = 0;
        frameCount = 0;
    }

    // ========================================================================
    // Inner class: Bullet
    // ========================================================================

    /**
     * Represents a bullet (projectile) in the game.
     * A bullet is modeled as a circle with a center position {@code (x, y)},
     * a {@code radius}, a velocity {@code (vx, vy)}, a polarity, and a flag
     * indicating whether it was fired by the player. The {@code (x, y)}
     * coordinates refer to the center of the bullet, not its top-left corner.
     * This is a pure-Java class with no AWT/Swing dependencies.
     */
    public static class Bullet {

        /** The x-coordinate of the bullet's center. */
        private double x;

        /** The y-coordinate of the bullet's center. */
        private double y;

        /** The horizontal velocity in pixels per update. */
        private final double vx;

        /** The vertical velocity in pixels per update. */
        private final double vy;

        /** The radius of the bullet. */
        private final int radius;

        /** The polarity of the bullet. */
        private final Polarity polarity;

        /** Whether this bullet was fired by the player (true) or an enemy (false). */
        private final boolean fromPlayer;

        /**
         * Creates a new bullet.
         *
         * @param x          the initial center x position
         * @param y          the initial center y position
         * @param vx         the horizontal velocity
         * @param vy         the vertical velocity
         * @param radius     the bullet radius
         * @param polarity   the bullet's polarity
         * @param fromPlayer true if fired by the player, false if enemy-fired
         */
        public Bullet(double x, double y, double vx, double vy, int radius,
                      Polarity polarity, boolean fromPlayer) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.radius = radius;
            this.polarity = polarity;
            this.fromPlayer = fromPlayer;
        }

        /**
         * Returns the x-coordinate of the center.
         *
         * @return center x position
         */
        public double getX() {
            return x;
        }

        /**
         * Returns the y-coordinate of the center.
         *
         * @return center y position
         */
        public double getY() {
            return y;
        }

        /**
         * Returns the horizontal velocity.
         *
         * @return vx
         */
        public double getVx() {
            return vx;
        }

        /**
         * Returns the vertical velocity.
         *
         * @return vy
         */
        public double getVy() {
            return vy;
        }

        /**
         * Returns the radius.
         *
         * @return bullet radius
         */
        public int getRadius() {
            return radius;
        }

        /**
         * Returns the polarity.
         *
         * @return bullet polarity
         */
        public Polarity getPolarity() {
            return polarity;
        }

        /**
         * Returns whether the bullet was fired by the player.
         *
         * @return true if player-fired, false if enemy-fired
         */
        public boolean isFromPlayer() {
            return fromPlayer;
        }

        /**
         * Sets the center x-coordinate.
         *
         * @param x new center x position
         */
        public void setX(double x) {
            this.x = x;
        }

        /**
         * Sets the center y-coordinate.
         *
         * @param y new center y position
         */
        public void setY(double y) {
            this.y = y;
        }
    }
}
