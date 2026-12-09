import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure-Java game model for an Ikaruga-style vertical shoot 'em up.
 * Contains no references to java.awt or javax.swing — all rendering
 * and input handling is managed externally.
 *
 * <p>Gameplay mechanics:</p>
 * <ul>
 *   <li>The player toggles polarity between CYAN and MAGENTA (key: E)</li>
 *   <li>Enemy bullets matching the player's polarity are absorbed (adding
 *       energy); bullets of the opposite polarity deal damage</li>
 *   <li>The player shoots bullets (key: SPACE)</li>
 *   <li>Player bullets only damage enemies whose polarity matches the
 *       bullet's own polarity; opposite-polarity shots pass through harmlessly</li>
 *   <li>Enemies descend from the top with randomized health, size,
 *       speed, polarity and fire rate &mdash; and they shoot back</li>
 *   <li>Enemies bounce off all four edges and stay on-screen (they no longer
 *       despawn at the bottom)</li>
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

    /** Vertical speed of player bullets while overdrive is active. */
    public static final int OVERDRIVE_BULLET_SPEED = -18;

    /** Damage dealt by a normal player bullet. */
    public static final int PLAYER_BULLET_DAMAGE = 1;

    /** Damage dealt by a player bullet while overdrive is active. */
    public static final int OVERDRIVE_BULLET_DAMAGE = 3;

    /** Vertical speed of enemy bullets (downward per update). */
    public static final int ENEMY_BULLET_SPEED = 5;

    /** Radius of player bullets. */
    public static final int PLAYER_BULLET_RADIUS = 4;

    /** Radius of enemy bullets. */
    public static final int ENEMY_BULLET_RADIUS = 6;

    /** Speed (pixels per update) of bullets aimed at the player by enemies. */
    public static final double ENEMY_AIM_BULLET_SPEED = 3.5;

    /** Score gained for destroying an enemy. */
    public static final int ENEMY_KILL_SCORE = 200;

    /** Minimum enemy radius (hitbox and visual size). */
    public static final int ENEMY_MIN_RADIUS = 18;

    /** Maximum enemy radius (hitbox and visual size). */
    public static final int ENEMY_MAX_RADIUS = 28;

    /** Minimum enemy hit points. */
    public static final int ENEMY_MIN_HEALTH = 4;

    /** Maximum enemy hit points. */
    public static final int ENEMY_MAX_HEALTH = 10;

    /** Minimum horizontal drift speed of an enemy. */
    public static final double ENEMY_MIN_SPEED_X = 0.6;

    /** Maximum horizontal drift speed of an enemy. */
    public static final double ENEMY_MAX_SPEED_X = 1.8;

    /** Minimum downward speed of an enemy. */
    public static final double ENEMY_MIN_SPEED_Y = 0.5;

    /** Maximum downward speed of an enemy. */
    public static final double ENEMY_MAX_SPEED_Y = 1.2;

    /** Fastest interval (frames) at which an enemy can fire. */
    public static final int ENEMY_MIN_SHOT_INTERVAL = 70;

    /** Slowest interval (frames) at which an enemy can fire. */
    public static final int ENEMY_MAX_SHOT_INTERVAL = 160;

    /** Energy gained per absorbed bullet. */
    public static final int ENERGY_PER_ABSORPTION = 10;

    /** Score gained per absorbed bullet. */
    public static final int ABSORB_SCORE = 50;

    /** Score gained when a player bullet destroys an enemy bullet. */
    public static final int BULLET_KILL_SCORE = 25;

    /** Minimum frames between player shots (cooldown). */
    public static final int SHOOT_COOLDOWN = 8;

    /** Frames between player shots while overdrive is active (rapid fire). */
    public static final int OVERDRIVE_SHOOT_COOLDOWN = 4;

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

    /** List of active enemies. */
    private final List<Enemy> enemies;

    /** RNG used to randomize enemy stats. */
    private final Random rng;

    /** Short-lived visual effects (explosions, absorb flashes). */
    private final List<Effect> effects;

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
        this.enemies = new ArrayList<>();
        this.effects = new ArrayList<>();
        this.rng = new Random();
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
     * Returns the list of active enemies.
     *
     * @return enemies
     */
    public List<Enemy> getEnemies() {
        return enemies;
    }

    /**
     * Returns the list of active visual effects.
     *
     * @return effects
     */
    public List<Effect> getEffects() {
        return effects;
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
     *
     * <p>While overdrive is active, shots fire faster, travel faster, and
     * deal extra damage.</p>
     */
    public void handleShoot() {
        if (state != GameState.PLAYING) {
            return;
        }
        boolean overdrive = player.isOverdrive();
        int cooldown = overdrive ? OVERDRIVE_SHOOT_COOLDOWN : SHOOT_COOLDOWN;
        if (frameCount % cooldown == 0) {
            int bulletX = player.getX() + player.getWidth() / 2;
            int bulletY = player.getY();
            int speed = overdrive ? OVERDRIVE_BULLET_SPEED : PLAYER_BULLET_SPEED;
            int damage = overdrive ? OVERDRIVE_BULLET_DAMAGE : PLAYER_BULLET_DAMAGE;
            playerBullets.add(new Bullet(bulletX, bulletY, 0, speed,
                    PLAYER_BULLET_RADIUS, player.getActivePolarity(), true,
                    damage));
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
        tickEffects();

        if (state != GameState.PLAYING) {
            return;
        }

        player.tickOverdrive();
        updatePlayerBullets();
        updateEnemyBullets();
        updateEnemies();
        resolveBulletCrossfire();
        resolvePlayerShots();
        checkCollisions();
        checkEnemyBodyCollisions();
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
                    spawnAbsorbFlash(bullet.getX(), bullet.getY(),
                            bullet.getPolarity());
                } else {
                    // Opposite polarity: take damage
                    player.takeDamage();
                    spawnExplosion(player.getX() + player.getWidth() / 2.0,
                            player.getY() + player.getHeight() / 2.0, 20);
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
     * Removes bullets that have gone off-screen. Because enemies now bounce
     * off all edges (and can sit below the player, firing upward or sideways),
     * a bullet is culled once its whole body is past any edge of the field.
     */
    private void cleanupBullets() {
        playerBullets.removeIf(GameModel::isOffField);
        enemyBullets.removeIf(GameModel::isOffField);
    }

    /**
     * Returns whether a bullet has moved entirely outside the playfield.
     *
     * @param b the bullet to test
     * @return true if the bullet is fully off any edge
     */
    private static boolean isOffField(Bullet b) {
        int r = b.getRadius();
        return b.getY() + r < 0
                || b.getY() - r > Player.BOUNDARY_HEIGHT
                || b.getX() + r < 0
                || b.getX() - r > Player.BOUNDARY_WIDTH;
    }

    // --- Enemy Behavior ---

    /**
     * Moves each enemy, bounces it off the side walls, and lets it fire
     * an aimed shot at the player whenever its individual cooldown elapses.
     */
    private void updateEnemies() {
        for (Enemy enemy : enemies) {
            enemy.move();
            if (enemy.getX() - enemy.getRadius() < 0
                    || enemy.getX() + enemy.getRadius() > Player.BOUNDARY_WIDTH) {
                enemy.reverseHorizontal();
            }
            // Bounce off the top and bottom edges so enemies stay on-screen
            // and never drift off or despawn at the vertical boundaries.
            if (enemy.getY() - enemy.getRadius() < 0) {
                enemy.setY(enemy.getRadius());
                enemy.reverseVertical();
            } else if (enemy.getY() + enemy.getRadius() > Player.BOUNDARY_HEIGHT) {
                enemy.setY(Player.BOUNDARY_HEIGHT - enemy.getRadius());
                enemy.reverseVertical();
            }
            enemy.tickShotTimer();
            if (enemy.canShoot()) {
                enemy.resetShotTimer();
                fireAimedShot(enemy);
            }
        }
    }

    /**
     * Fires a single bullet from the enemy toward the player's center.
     * The bullet carries the enemy's polarity, so the player can absorb
     * it by matching polarity or must dodge it otherwise.
     *
     * @param enemy the firing enemy
     */
    private void fireAimedShot(Enemy enemy) {
        double targetX = player.getX() + player.getWidth() / 2.0;
        double targetY = player.getY() + player.getHeight() / 2.0;
        double dx = targetX - enemy.getX();
        double dy = targetY - enemy.getY();
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist == 0) {
            dx = 0;
            dy = 1;
            dist = 1;
        }
        double vx = dx / dist * ENEMY_AIM_BULLET_SPEED;
        double vy = dy / dist * ENEMY_AIM_BULLET_SPEED;
        enemyBullets.add(new Bullet(enemy.getX(), enemy.getY() + enemy.getRadius(),
                vx, vy, ENEMY_BULLET_RADIUS, enemy.getPolarity(), false));
    }

    /**
     * Resolves player shots hitting enemies. A bullet only damages an enemy
     * whose polarity matches its own; opposite-polarity bullets pass through
     * harmlessly. Each damaging hit deals one damage and consumes the bullet;
     * a destroyed enemy awards {@link #ENEMY_KILL_SCORE}.
     */
    private void resolvePlayerShots() {
        List<Bullet> spentBullets = new ArrayList<>();
        List<Enemy> destroyed = new ArrayList<>();

        for (Enemy enemy : enemies) {
            for (Bullet pb : playerBullets) {
                if (spentBullets.contains(pb)) {
                    continue;
                }
                // Same-colored bullets only damage same-colored enemies.
                if (pb.getPolarity() == enemy.getPolarity()
                        && bulletHitsEnemy(pb, enemy)) {
                    spentBullets.add(pb);
                    if (enemy.takeDamage(pb.getDamage())) {
                        destroyed.add(enemy);
                        score += ENEMY_KILL_SCORE;
                        spawnExplosion(enemy.getX(), enemy.getY(),
                                enemy.getRadius());
                        break; // enemy is gone; stop testing bullets against it
                    }
                }
            }
        }

        playerBullets.removeAll(spentBullets);
        enemies.removeAll(destroyed);
    }

    /**
     * Tests whether a player bullet overlaps an enemy's circular body.
     *
     * @param bullet the player bullet
     * @param enemy  the enemy
     * @return true if the bullet hits the enemy
     */
    private static boolean bulletHitsEnemy(Bullet bullet, Enemy enemy) {
        double dx = bullet.getX() - enemy.getX();
        double dy = bullet.getY() - enemy.getY();
        double radii = bullet.getRadius() + enemy.getRadius();
        return dx * dx + dy * dy <= radii * radii;
    }

    /**
     * Handles enemy bodies ramming the player: the player takes damage
     * and the enemy is destroyed.
     */
    private void checkEnemyBodyCollisions() {
        List<Enemy> toRemove = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemyIntersectsPlayer(enemy)) {
                player.takeDamage();
                spawnExplosion(enemy.getX(), enemy.getY(), enemy.getRadius());
                toRemove.add(enemy);
            }
        }
        enemies.removeAll(toRemove);
    }

    /**
     * Tests whether an enemy's circular body overlaps the player's rectangle.
     *
     * @param enemy the enemy to test
     * @return true if collision detected
     */
    private boolean enemyIntersectsPlayer(Enemy enemy) {
        double nearestX = clampToRange(enemy.getX(),
                player.getX(), player.getX() + player.getWidth());
        double nearestY = clampToRange(enemy.getY(),
                player.getY(), player.getY() + player.getHeight());
        double dx = enemy.getX() - nearestX;
        double dy = enemy.getY() - nearestY;
        return dx * dx + dy * dy <= (double) enemy.getRadius() * enemy.getRadius();
    }

    // --- Enemy Spawning ---

    /**
     * Spawns a new enemy at the top of the field with randomized stats:
     * size, health, drift and descent speed, polarity, and fire rate.
     */
    public void spawnEnemy() {
        int radius = randomInt(ENEMY_MIN_RADIUS, ENEMY_MAX_RADIUS);
        Polarity polarity = rng.nextBoolean() ? Polarity.CYAN : Polarity.MAGENTA;
        int health = randomInt(ENEMY_MIN_HEALTH, ENEMY_MAX_HEALTH);
        double vx = randomDouble(ENEMY_MIN_SPEED_X, ENEMY_MAX_SPEED_X);
        if (rng.nextBoolean()) {
            vx = -vx;
        }
        double vy = randomDouble(ENEMY_MIN_SPEED_Y, ENEMY_MAX_SPEED_Y);
        int shotInterval = randomInt(ENEMY_MIN_SHOT_INTERVAL, ENEMY_MAX_SHOT_INTERVAL);
        int x = radius + rng.nextInt(Math.max(1, Player.BOUNDARY_WIDTH - 2 * radius));
        // Spawn just inside the top edge so the vertical bounce keeps the
        // enemy on-screen instead of sliding in from off the top.
        enemies.add(new Enemy(x, radius, radius, polarity, health, vx, vy,
                shotInterval));
    }

    /**
     * Spawns an enemy bullet at the given position with the given polarity,
     * falling straight down at {@link #ENEMY_BULLET_SPEED}.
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

    /**
     * Returns a uniformly distributed random integer in {@code [min, max]}.
     *
     * @param min the inclusive lower bound
     * @param max the inclusive upper bound
     * @return a random value in range
     */
    private int randomInt(int min, int max) {
        return min + rng.nextInt(max - min + 1);
    }

    /**
     * Returns a uniformly distributed random double in {@code [min, max)}.
     *
     * @param min the inclusive lower bound
     * @param max the exclusive upper bound
     * @return a random value in range
     */
    private double randomDouble(double min, double max) {
        return min + rng.nextDouble() * (max - min);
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
        player.clearOverdrive();
        player.setLives(Player.DEFAULT_LIVES);
        playerBullets.clear();
        enemyBullets.clear();
        enemies.clear();
        effects.clear();
        state = GameState.PLAYING;
        score = 0;
        frameCount = 0;
    }

    // --- Visual Effects ---

    /**
     * Queues a fading explosion at the given position.
     *
     * @param x      the center x position
     * @param y      the center y position
     * @param radius the blast radius (controls the sprite size)
     */
    public void spawnExplosion(double x, double y, int radius) {
        effects.add(new Effect(x, y, radius, 30, EffectKind.EXPLOSION, null));
    }

    /**
     * Queues a brief polarity-colored flash where a bullet was absorbed.
     *
     * @param x        the center x position
     * @param y        the center y position
     * @param polarity the polarity of the absorbed bullet
     */
    public void spawnAbsorbFlash(double x, double y, Polarity polarity) {
        effects.add(new Effect(x, y, 14, 18, EffectKind.ABSORB, polarity));
    }

    /**
     * Ages all active effects by one tick and removes expired ones.
     */
    private void tickEffects() {
        for (Effect effect : effects) {
            effect.age++;
        }
        effects.removeIf(e -> e.age >= e.duration);
    }

    // ========================================================================
    // Inner class: Effect
    // ========================================================================

    /** The kinds of short-lived visual effects the model can emit. */
    public enum EffectKind {
        /** A fading explosion burst. */
        EXPLOSION,
        /** A polarity-colored absorb flash. */
        ABSORB
    }

    /**
     * A short-lived, purely visual effect emitted by the model when
     * something notable happens (enemy destroyed, bullet absorbed, hit
     * taken). The renderer reads these to draw sprites/animations; the
     * effect itself carries no gameplay meaning. This is a pure-Java
     * class with no AWT/Swing dependencies.
     */
    public static class Effect {

        /** The center x position of the effect. */
        private final double x;

        /** The center y position of the effect. */
        private final double y;

        /** The nominal blast radius in pixels. */
        private final int radius;

        /** Frames elapsed since the effect started. */
        private int age;

        /** Total lifetime of the effect in frames. */
        private final int duration;

        /** What kind of effect this is. */
        private final EffectKind kind;

        /** The polarity associated with the effect, or {@code null}. */
        private final Polarity polarity;

        /**
         * Creates a new visual effect.
         *
         * @param x        the center x position
         * @param y        the center y position
         * @param radius   the nominal blast radius
         * @param duration lifetime in frames
         * @param kind     the effect kind
         * @param polarity the associated polarity (may be {@code null})
         */
        public Effect(double x, double y, int radius, int duration,
                      EffectKind kind, Polarity polarity) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.duration = duration;
            this.kind = kind;
            this.polarity = polarity;
            this.age = 0;
        }

        /** @return the center x position */
        public double getX() {
            return x;
        }

        /** @return the center y position */
        public double getY() {
            return y;
        }

        /** @return the nominal blast radius */
        public int getRadius() {
            return radius;
        }

        /** @return frames elapsed since the effect started */
        public int getAge() {
            return age;
        }

        /** @return the total lifetime in frames */
        public int getDuration() {
            return duration;
        }

        /** @return how far through its life the effect is, in {@code [0, 1]} */
        public double getProgress() {
            return Math.min(1.0, (double) age / duration);
        }

        /** @return the effect kind */
        public EffectKind getKind() {
            return kind;
        }

        /** @return the associated polarity, or {@code null} */
        public Polarity getPolarity() {
            return polarity;
        }
    }

    // ========================================================================
    // Inner class: Enemy
    // ========================================================================

    /**
     * Represents an enemy ship in the game. Enemies descend from the top
     * of the field, drift sideways (bouncing off the walls), and fire aimed
     * shots at the player. Each enemy is spawned with randomized size,
     * health, speed, polarity, and fire rate. Like {@link Bullet}, the
     * {@code (x, y)} coordinates refer to the center of the enemy's
     * circular body. This is a pure-Java class with no AWT/Swing
     * dependencies.
     */
    public static class Enemy {

        /** The x-coordinate of the enemy's center. */
        private double x;

        /** The y-coordinate of the enemy's center. */
        private double y;

        /** The horizontal velocity in pixels per update. */
        private double vx;

        /** The downward velocity in pixels per update. */
        private double vy;

        /** The radius of the enemy's circular body. */
        private final int radius;

        /** The polarity of the enemy (and of the bullets it fires). */
        private final Polarity polarity;

        /** Remaining hit points. */
        private int health;

        /** Maximum hit points (for health bar rendering). */
        private final int maxHealth;

        /** Frames between shots for this enemy. */
        private final int shotInterval;

        /** Countdown to the next shot. */
        private int shotTimer;

        /**
         * Creates a new enemy.
         *
         * @param x            the initial center x position
         * @param y            the initial center y position
         * @param radius       the body radius
         * @param polarity     the enemy polarity
         * @param health       the starting hit points
         * @param vx           the horizontal velocity
         * @param vy           the downward velocity
         * @param shotInterval frames between shots
         */
        public Enemy(double x, double y, int radius, Polarity polarity,
                     int health, double vx, double vy, int shotInterval) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.polarity = polarity;
            this.health = health;
            this.maxHealth = health;
            this.vx = vx;
            this.vy = vy;
            this.shotInterval = shotInterval;
            this.shotTimer = shotInterval / 2;
        }

        /**
         * Advances the enemy by one tick.
         */
        public void move() {
            x += vx;
            y += vy;
        }

        /**
         * Flips the horizontal velocity so the enemy bounces off a wall.
         */
        public void reverseHorizontal() {
            vx = -vx;
        }

        /**
         * Flips the vertical velocity so the enemy bounces off the top or
         * bottom edge of the field.
         */
        public void reverseVertical() {
            vy = -vy;
        }

        /**
         * Sets the center y-coordinate (used to clamp the enemy inside the
         * vertical bounds when it bounces).
         *
         * @param y new center y position
         */
        public void setY(double y) {
            this.y = y;
        }

        /**
         * Counts the shot cooldown down by one tick.
         */
        public void tickShotTimer() {
            shotTimer--;
        }

        /**
         * Returns whether the enemy is ready to fire again.
         *
         * @return true when its cooldown has elapsed
         */
        public boolean canShoot() {
            return shotTimer <= 0;
        }

        /**
         * Restarts the shot countdown after firing.
         */
        public void resetShotTimer() {
            shotTimer = shotInterval;
        }

        /**
         * Applies one point of damage.
         *
         * @return true if this damage destroyed the enemy
         */
        public boolean takeDamage() {
            return takeDamage(1);
        }

        /**
         * Applies the given amount of damage.
         *
         * @param amount the damage to apply
         * @return true if this damage destroyed the enemy
         */
        public boolean takeDamage(int amount) {
            health -= amount;
            return health <= 0;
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
         * Returns the body radius.
         *
         * @return enemy radius
         */
        public int getRadius() {
            return radius;
        }

        /**
         * Returns the enemy's polarity.
         *
         * @return enemy polarity
         */
        public Polarity getPolarity() {
            return polarity;
        }

        /**
         * Returns the remaining hit points.
         *
         * @return current health
         */
        public int getHealth() {
            return health;
        }

        /**
         * Returns the maximum hit points.
         *
         * @return max health
         */
        public int getMaxHealth() {
            return maxHealth;
        }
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

        /** Hit points of damage this bullet deals when it strikes an enemy. */
        private final int damage;

        /**
         * Creates a new bullet that deals one point of damage.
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
            this(x, y, vx, vy, radius, polarity, fromPlayer,
                    PLAYER_BULLET_DAMAGE);
        }

        /**
         * Creates a new bullet with an explicit damage value.
         *
         * @param x          the initial center x position
         * @param y          the initial center y position
         * @param vx         the horizontal velocity
         * @param vy         the vertical velocity
         * @param radius     the bullet radius
         * @param polarity   the bullet's polarity
         * @param fromPlayer true if fired by the player, false if enemy-fired
         * @param damage     the damage dealt when hitting an enemy
         */
        public Bullet(double x, double y, double vx, double vy, int radius,
                      Polarity polarity, boolean fromPlayer, int damage) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.radius = radius;
            this.polarity = polarity;
            this.fromPlayer = fromPlayer;
            this.damage = damage;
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
         * Returns the damage this bullet deals when it hits an enemy.
         *
         * @return damage amount
         */
        public int getDamage() {
            return damage;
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
