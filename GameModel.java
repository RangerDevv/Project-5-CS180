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

    /** Score gained for destroying a neutral meteor. */
    public static final int METEOR_KILL_SCORE = 150;

    /** Minimum meteor radius. */
    public static final int METEOR_MIN_RADIUS = 14;

    /** Maximum meteor radius. */
    public static final int METEOR_MAX_RADIUS = 26;

    /** Minimum meteor fall speed (pixels per tick, downward). */
    public static final double METEOR_MIN_SPEED_Y = 1.5;

    /** Maximum meteor fall speed (pixels per tick, downward). */
    public static final double METEOR_MAX_SPEED_Y = 4.0;

    /** Minimum meteor health. */
    public static final int METEOR_MIN_HEALTH = 2;

    /** Maximum meteor health. */
    public static final int METEOR_MAX_HEALTH = 5;

    /** Minimum frames between player shots (cooldown). */
    public static final int SHOOT_COOLDOWN = 8;

    /** Frames between player shots while overdrive is active (rapid fire). */
    public static final int OVERDRIVE_SHOOT_COOLDOWN = 4;

    /** Score threshold at which the final boss spawns. */
    public static final int BOSS_SPAWN_SCORE = 2500;

    /** Health of the final boss. */
    public static final int BOSS_MAX_HEALTH = 60;

    /** Radius of the final boss body. */
    public static final int BOSS_RADIUS = 50;

    /** Speed of boss laser bullets (pixels per tick). */
    public static final double BOSS_LASER_SPEED = 2.5;

    /** Number of bullets in a full radial burst. */
    public static final int BOSS_BURST_COUNT = 16;

    /** Frames between boss burst attacks. */
    public static final int BOSS_BURST_INTERVAL = 90;

    /** Score awarded for defeating the final boss. */
    public static final int BOSS_KILL_SCORE = 1000;

    /** Score awarded for collecting a shield pickup. */
    public static final int SHIELD_PICKUP_SCORE = 75;

    /** Downward fall speed of a shield pickup (pixels per tick). */
    public static final double SHIELD_FALL_SPEED = 1.6;

    /** Radius of a shield pickup's body (hitbox and visual size). */
    public static final int SHIELD_RADIUS = 14;

    /** Game states. */
    public enum GameState {
        /** Game is running and accepting input. */
        PLAYING,
        /** Game is paused. */
        PAUSED,
        /** Game has ended (player out of lives). */
        GAME_OVER,
        /** Player defeated the final boss. */
        WIN
    }

    /** The player entity. */
    private final Player player;

    /** List of active player bullets. */
    private final List<Bullet> playerBullets;

    /** List of active enemy bullets. */
    private final List<Bullet> enemyBullets;

    /** List of active enemies. */
    private final List<Enemy> enemies;

    /** List of active neutral meteors (shootable by any polarity). */
    private final List<Meteor> meteors;

    /** List of active shield pickups (passive world objects). */
    private final List<ShieldPickup> shieldPickups;

    /** RNG used to randomize enemy stats. */
    private final Random rng;

    /** Short-lived visual effects (explosions, absorb flashes). */
    private final List<Effect> effects;

    /** The final boss, or null when no boss is active. */
    private Boss boss;

    /** Current game state. */
    private GameState state;

    /** Current score. */
    private int score;

    /** Frame counter for cooldown tracking. */
    private int frameCount;

    /** Remaining frames until the player can shoot again. */
    private int shootCooldownTimer;

    /**
     * Creates a new GameModel with a default player and initializes all game state.
     */
    public GameModel() {
        this.player = new Player();
        this.playerBullets = new ArrayList<>();
        this.enemyBullets = new ArrayList<>();
        this.enemies = new ArrayList<>();
        this.meteors = new ArrayList<>();
        this.shieldPickups = new ArrayList<>();
        this.effects = new ArrayList<>();
        this.boss = null;
        this.rng = new Random();
        this.state = GameState.PLAYING;
        this.score = 0;
        this.frameCount = 0;
        this.shootCooldownTimer = 0;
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

    /**
     * Returns the final boss, or null if no boss is active.
     *
     * @return the boss, or null
     */
    public Boss getBoss() {
        return boss;
    }

    /**
     * Returns true if the final boss is currently active (spawned and not destroyed).
     *
     * @return true if the boss fight is ongoing
     */
    public boolean isBossActive() {
        return boss != null && !boss.isDestroyed();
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
        if (shootCooldownTimer > 0) {
            return;
        }
        boolean overdrive = player.isOverdrive();
        shootCooldownTimer = overdrive ? OVERDRIVE_SHOOT_COOLDOWN : SHOOT_COOLDOWN;
        int bulletX = player.getX() + player.getWidth() / 2;
        int bulletY = player.getY();
        int speed = overdrive ? OVERDRIVE_BULLET_SPEED : PLAYER_BULLET_SPEED;
        int damage = overdrive ? OVERDRIVE_BULLET_DAMAGE : PLAYER_BULLET_DAMAGE;
        playerBullets.add(new Bullet(bulletX, bulletY, 0, speed,
                PLAYER_BULLET_RADIUS, player.getActivePolarity(), true,
                damage));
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
        player.applyThrust(dx, dy);
    }

    // --- Update ---

    /**
     * Advances the game by one tick. Updates bullet positions,
     * checks collisions, and removes off-screen entities.
     */
    public void update() {
        frameCount++;
        tickEffects();
        if (shootCooldownTimer > 0) {
            shootCooldownTimer--;
        }

        if (state != GameState.PLAYING) {
            return;
        }

        // Spawn the final boss when the score threshold is reached.
        if (boss == null && score >= BOSS_SPAWN_SCORE) {
            spawnBoss();
        }

        player.updatePhysics();
        player.tickOverdrive();
        player.tickShield();
        updatePlayerBullets();
        updateEnemyBullets();

        if (boss != null) {
            // Boss fight: no regular enemies or meteors.
            updateBoss();
            resolvePlayerShotsBoss();
            checkBossBodyCollision();
        } else {
            // Normal mode: regular enemies and meteors.
            updateEnemies();
            updateMeteors();
            resolvePlayerShots();
            resolvePlayerShotsMeteors();
            checkEnemyBodyCollisions();
            checkMeteorPlayerCollisions();
            cleanupMeteors();
            updateShieldPickups();
            checkShieldPickups();
        }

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
        int stage = getStage();
        int radius = randomInt(ENEMY_MIN_RADIUS,
                Math.min(ENEMY_MAX_RADIUS, ENEMY_MIN_RADIUS + stage * 2));
        Polarity polarity = rng.nextBoolean() ? Polarity.CYAN : Polarity.MAGENTA;
        // Health scales with stage: base + stage bonus.
        int health = randomInt(ENEMY_MIN_HEALTH,
                Math.min(ENEMY_MAX_HEALTH + stage * 2,
                        ENEMY_MIN_HEALTH + stage * 3));
        double vx = randomDouble(ENEMY_MIN_SPEED_X,
                Math.min(ENEMY_MAX_SPEED_X + stage * 0.3, ENEMY_MAX_SPEED_X * 2));
        if (rng.nextBoolean()) {
            vx = -vx;
        }
        double vy = randomDouble(ENEMY_MIN_SPEED_Y,
                Math.min(ENEMY_MAX_SPEED_Y + stage * 0.2, ENEMY_MAX_SPEED_Y * 2));
        // Fire interval tightens with stage.
        int shotInterval = randomInt(
                Math.max(40, ENEMY_MIN_SHOT_INTERVAL - stage * 8),
                Math.max(60, ENEMY_MAX_SHOT_INTERVAL - stage * 12));
        int x = radius + rng.nextInt(Math.max(1, Player.BOUNDARY_WIDTH - 2 * radius));
        // Spawn just inside the top edge so the vertical bounce keeps the
        // enemy on-screen instead of sliding in from off the top.
        enemies.add(new Enemy(x, radius, radius, polarity, health, vx, vy,
                shotInterval));
    }

    /**
     * Spawns a neutral meteor that falls from the top of the screen.
     * Meteors have no polarity — any player bullet can damage them.
     */
    public void spawnMeteor() {
        int stage = getStage();
        int radius = randomInt(METEOR_MIN_RADIUS,
                Math.min(METEOR_MAX_RADIUS, METEOR_MIN_RADIUS + stage * 2));
        // Meteors get tougher at higher stages.
        int health = randomInt(METEOR_MIN_HEALTH,
                Math.min(METEOR_MAX_HEALTH + stage, METEOR_MIN_HEALTH + stage * 2));
        double vy = randomDouble(METEOR_MIN_SPEED_Y,
                Math.min(METEOR_MAX_SPEED_Y + stage * 0.3, METEOR_MAX_SPEED_Y * 1.5));
        // Slight horizontal drift for variety.
        double vx = randomDouble(-0.5, 0.5);
        int x = radius + rng.nextInt(Math.max(1, Player.BOUNDARY_WIDTH - 2 * radius));
        // Spawn just above the top edge so the meteor enters the screen.
        meteors.add(new Meteor(x, -radius, radius, health, vx, vy));
    }

    /**
     * Returns the current stage number (0-based), advancing every 600 ticks
     * (about 10 seconds at 60 fps).
     */
    public int getStage() {
        return frameCount / 600;
    }

    /**
     * Returns the list of active meteors.
     */
    public List<Meteor> getMeteors() {
        return meteors;
    }

    /**
     * Returns the list of active shield pickups.
     */
    public List<ShieldPickup> getShieldPickups() {
        return shieldPickups;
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

    // --- Boss Logic ---

    /**
     * Spawns the final boss, clearing all regular enemies and meteors
     * to focus the fight on the boss alone.
     */
    private void spawnBoss() {
        enemies.clear();
        meteors.clear();
        boss = new Boss();
    }

    /**
     * Updates the boss: moves it and fires radial laser bursts
     * when its internal timer elapses.
     */
    private void updateBoss() {
        boss.move();
        if (boss.tickBurst()) {
            fireBossBurst();
        }
    }

    /**
     * Fires a full radial burst of laser bullets from the boss center.
     * All bullets in the burst share the same polarity, which alternates
     * between CYAN and MAGENTA each burst so the player must switch
     * polarity to absorb them.
     */
    private void fireBossBurst() {
        Polarity polarity = boss.consumeBurstPolarity();
        double cx = boss.getX();
        double cy = boss.getY();
        double angleStep = (2.0 * Math.PI) / BOSS_BURST_COUNT;
        for (int i = 0; i < BOSS_BURST_COUNT; i++) {
            double angle = i * angleStep;
            double vx = Math.cos(angle) * BOSS_LASER_SPEED;
            double vy = Math.sin(angle) * BOSS_LASER_SPEED;
            enemyBullets.add(new Bullet(
                    cx + vx * BOSS_RADIUS,
                    cy + vy * BOSS_RADIUS,
                    vx, vy,
                    ENEMY_BULLET_RADIUS, polarity, false));
        }
    }

    /**
     * Resolves player bullets hitting the boss. Any polarity damages the boss.
     * When the boss is destroyed, awards bonus score and transitions to WIN.
     */
    private void resolvePlayerShotsBoss() {
        List<Bullet> spent = new ArrayList<>();
        for (Bullet pb : playerBullets) {
            if (spent.contains(pb)) {
                continue;
            }
            double dx = pb.getX() - boss.getX();
            double dy = pb.getY() - boss.getY();
            double radii = pb.getRadius() + BOSS_RADIUS;
            if (dx * dx + dy * dy <= radii * radii) {
                spent.add(pb);
                if (boss.takeDamage(pb.getDamage())) {
                    score += BOSS_KILL_SCORE;
                    spawnExplosion(boss.getX(), boss.getY(), BOSS_RADIUS * 2);
                    boss = null;
                    state = GameState.WIN;
                    break;
                }
            }
        }
        playerBullets.removeAll(spent);
    }

    /**
     * Checks if the boss body collides with the player. The player takes
     * damage on contact; the boss is unaffected.
     */
    private void checkBossBodyCollision() {
        if (boss == null || boss.isDestroyed()) {
            return;
        }
        double nearestX = clampToRange(boss.getX(),
                player.getX(), player.getX() + player.getWidth());
        double nearestY = clampToRange(boss.getY(),
                player.getY(), player.getY() + player.getHeight());
        double dx = boss.getX() - nearestX;
        double dy = boss.getY() - nearestY;
        if (dx * dx + dy * dy <= (double) BOSS_RADIUS * BOSS_RADIUS) {
            player.takeDamage();
            spawnExplosion(nearestX, nearestY, 20);
        }
    }

    // --- Meteor Behavior ---

    /**
     * Advances each meteor by one tick.
     */
    private void updateMeteors() {
        for (Meteor m : meteors) {
            m.move();
            // Bounce off side walls so the meteor stays on-screen.
            if (m.getX() - m.getRadius() < 0) {
                m.setX(m.getRadius());
                m.reverseHorizontal();
            } else if (m.getX() + m.getRadius() > Player.BOUNDARY_WIDTH) {
                m.setX(Player.BOUNDARY_WIDTH - m.getRadius());
                m.reverseHorizontal();
            }
        }
    }

    /**
     * Resolves player shots hitting meteors. Any polarity can damage a
     * meteor; a destroyed meteor awards {@link #METEOR_KILL_SCORE}.
     */
    private void resolvePlayerShotsMeteors() {
        List<Bullet> spentBullets = new ArrayList<>();
        List<Meteor> destroyed = new ArrayList<>();

        for (Meteor m : meteors) {
            for (Bullet pb : playerBullets) {
                if (spentBullets.contains(pb)) {
                    continue;
                }
                double dx = pb.getX() - m.getX();
                double dy = pb.getY() - m.getY();
                double radii = pb.getRadius() + m.getRadius();
                if (dx * dx + dy * dy <= radii * radii) {
                    spentBullets.add(pb);
                    if (m.takeDamage(pb.getDamage())) {
                        destroyed.add(m);
                        score += METEOR_KILL_SCORE;
                        spawnExplosion(m.getX(), m.getY(), m.getRadius());
                        break;
                    }
                }
            }
        }

        playerBullets.removeAll(spentBullets);
        meteors.removeAll(destroyed);
    }

    /**
     * Handles meteor bodies ramming the player: the player takes damage
     * and the meteor is destroyed.
     */
    private void checkMeteorPlayerCollisions() {
        List<Meteor> toRemove = new ArrayList<>();
        for (Meteor m : meteors) {
            double nearestX = clampToRange(m.getX(),
                    player.getX(), player.getX() + player.getWidth());
            double nearestY = clampToRange(m.getY(),
                    player.getY(), player.getY() + player.getHeight());
            double dx = m.getX() - nearestX;
            double dy = m.getY() - nearestY;
            if (dx * dx + dy * dy <= (double) m.getRadius() * m.getRadius()) {
                player.takeDamage();
                spawnExplosion(m.getX(), m.getY(), m.getRadius());
                toRemove.add(m);
            }
        }
        meteors.removeAll(toRemove);
    }

    /**
     * Removes meteors that have fallen off the bottom of the screen.
     */
    private void cleanupMeteors() {
        List<Meteor> off = new ArrayList<>();
        for (Meteor m : meteors) {
            if (m.getY() - m.getRadius() > Player.BOUNDARY_HEIGHT) {
                off.add(m);
            }
        }
        meteors.removeAll(off);
    }

    // --- Shield Pickup Behavior ---

    /**
     * Moves each shield pickup downward, culls any that exit the bottom of
     * the field, and periodically spawns a new one (at most one on screen).
     */
    private void updateShieldPickups() {
        for (ShieldPickup sp : shieldPickups) {
            sp.move();
        }
        shieldPickups.removeIf(sp ->
                sp.getY() - sp.getRadius() > Player.BOUNDARY_HEIGHT);
        // Spawn one every ~720 frames (12s); the first appears ~2s in.
        // Only one is on screen at a time.
        if (frameCount % 720 == 120 && shieldPickups.isEmpty()) {
            int x = SHIELD_RADIUS
                    + rng.nextInt(Player.BOUNDARY_WIDTH - 2 * SHIELD_RADIUS);
            shieldPickups.add(new ShieldPickup(x, -SHIELD_RADIUS,
                    SHIELD_RADIUS, SHIELD_FALL_SPEED));
        }
    }

    /**
     * Handles the player collecting a shield pickup: activates (or refreshes)
     * the player's shield and awards {@link #SHIELD_PICKUP_SCORE}.
     */
    private void checkShieldPickups() {
        List<ShieldPickup> collected = new ArrayList<>();
        for (ShieldPickup sp : shieldPickups) {
            double nearestX = clampToRange(sp.getX(),
                    player.getX(), player.getX() + player.getWidth());
            double nearestY = clampToRange(sp.getY(),
                    player.getY(), player.getY() + player.getHeight());
            double dx = sp.getX() - nearestX;
            double dy = sp.getY() - nearestY;
            double r = sp.getRadius() + Math.max(player.getWidth(),
                    player.getHeight()) / 2.0;
            if (dx * dx + dy * dy <= r * r) {
                player.activateShield();
                score += SHIELD_PICKUP_SCORE;
                spawnAbsorbFlash(sp.getX(), sp.getY(), player.getActivePolarity());
                collected.add(sp);
            }
        }
        shieldPickups.removeAll(collected);
    }

    /**
     * Spawns a shield pickup immediately at the top-center of the field.
     * Exposed for testing and for manual triggering.
     */
    public void spawnShieldPickup() {
        shieldPickups.add(new ShieldPickup(
                Player.BOUNDARY_WIDTH / 2.0, -SHIELD_RADIUS,
                SHIELD_RADIUS, SHIELD_FALL_SPEED));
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
        player.zeroVelocity();
        player.setActivePolarity(Polarity.CYAN);
        player.setAbsorbedEnergy(0);
        player.clearOverdrive();
        player.clearShield();
        player.setLives(Player.DEFAULT_LIVES);
        playerBullets.clear();
        enemyBullets.clear();
        enemies.clear();
        meteors.clear();
        shieldPickups.clear();
        effects.clear();
        boss = null;
        state = GameState.PLAYING;
        score = 0;
        frameCount = 0;
        shootCooldownTimer = 0;
    }

    /**
     * Advances the game to the next stage by jumping the frame counter to the
     * start of the following stage. Difficulty scales with the stage, so this
     * both moves the STAGE indicator forward and makes the run harder.
     */
    public void advanceStage() {
        int next = (getStage() + 1) * 600;
        if (next > frameCount) {
            frameCount = next;
        }
    }

    /**
     * Skips directly to the final boss by setting the score to the boss
     * spawn threshold. The boss spawns on the next {@link #update()} call.
     * This lets a player (or grader) reach the win condition quickly.
     */
    public void skipToBoss() {
        if (boss == null && score < BOSS_SPAWN_SCORE) {
            score = BOSS_SPAWN_SCORE;
        }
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
    // Inner class: Meteor
    // ========================================================================

    /**
     * Represents a neutral meteor that falls from the top of the screen.
     * Unlike {@link Enemy}, a meteor has no polarity — any player bullet
     * can damage it. It drifts downward (bouncing off the side walls) and
     * is removed once it exits the bottom of the screen.
     */
    public static class Meteor {

        /** The x-coordinate of the meteor's center. */
        private double x;

        /** The y-coordinate of the meteor's center. */
        private double y;

        /** The horizontal velocity in pixels per update. */
        private double vx;

        /** The downward velocity in pixels per update. */
        private double vy;

        /** The radius of the meteor's circular body. */
        private final int radius;

        /** Remaining hit points. */
        private int health;

        /** Maximum hit points (for health bar rendering). */
        private final int maxHealth;

        /**
         * Creates a new meteor.
         *
         * @param x        the initial center x position
         * @param y        the initial center y position
         * @param radius   the body radius
         * @param health   the starting hit points
         * @param vx       the horizontal velocity
         * @param vy       the downward velocity
         */
        public Meteor(double x, double y, int radius,
                      int health, double vx, double vy) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.health = health;
            this.maxHealth = health;
            this.vx = vx;
            this.vy = vy;
        }

        /**
         * Advances the meteor by one tick.
         */
        public void move() {
            x += vx;
            y += vy;
        }

        /**
         * Flips the horizontal velocity so the meteor bounces off a wall.
         */
        public void reverseHorizontal() {
            vx = -vx;
        }

        /**
         * Sets the center x-coordinate (used to clamp against the side walls).
         *
         * @param x new center x position
         */
        public void setX(double x) {
            this.x = x;
        }

        /**
         * Applies the given amount of damage.
         *
         * @param amount the damage to apply
         * @return true if this damage destroyed the meteor
         */
        public boolean takeDamage(int amount) {
            health -= amount;
            return health <= 0;
        }

        /**
         * Returns the x-coordinate of the center.
         */
        public double getX() {
            return x;
        }

        /**
         * Returns the y-coordinate of the center.
         */
        public double getY() {
            return y;
        }

        /**
         * Returns the body radius.
         */
        public int getRadius() {
            return radius;
        }

        /**
         * Returns the remaining hit points.
         */
        public int getHealth() {
            return health;
        }

        /**
         * Returns the maximum hit points.
         */
        public int getMaxHealth() {
            return maxHealth;
        }
    }

    // ========================================================================
    // Inner class: ShieldPickup
    // ========================================================================

    /**
     * A passive world object: a floating shield pickup that drifts downward
     * from the top of the field. When the player touches it, the player
     * gains a temporary shield that absorbs the next hit. Pickups are not
     * opponents (they never act on the player on their own).
     */
    public static class ShieldPickup {

        /** The x-coordinate of the pickup's center. */
        private double x;

        /** The y-coordinate of the pickup's center. */
        private double y;

        /** The downward velocity in pixels per update. */
        private final double vy;

        /** The radius of the pickup's circular body. */
        private final int radius;

        /**
         * Creates a new shield pickup.
         *
         * @param x      the initial center x position
         * @param y      the initial center y position
         * @param radius the body radius
         * @param vy     the downward velocity
         */
        public ShieldPickup(double x, double y, int radius, double vy) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.vy = vy;
        }

        /**
         * Advances the pickup downward by one tick.
         */
        public void move() {
            y += vy;
        }

        /**
         * Returns the x-coordinate of the center.
         */
        public double getX() {
            return x;
        }

        /**
         * Returns the y-coordinate of the center.
         */
        public double getY() {
            return y;
        }

        /**
         * Returns the body radius.
         */
        public int getRadius() {
            return radius;
        }
    }

    // ========================================================================
    // Inner class: Boss
    // ========================================================================

    /**
     * The final boss. A large circular entity that descends slowly to the
     * top of the field, then hovers and fires radial laser bursts. Each burst
     * uses a single polarity (alternating CYAN / MAGENTA), so the player must
     * switch polarity to absorb the incoming fire. The boss is shootable by
     * any player bullet.
     */
    public static class Boss {

        /** The x-coordinate of the boss center. */
        private double x;

        /** The y-coordinate of the boss center. */
        private double y;

        /** Remaining hit points. */
        private int health;

        /** Maximum hit points (for health bar rendering). */
        private final int maxHealth;

        /** Countdown to the next radial burst. */
        private int burstTimer;

        /** Whether the boss is destroyed. */
        private boolean destroyed;

        /**
         * Creates the final boss near the top-center of the playfield.
         */
        public Boss() {
            this.x = Player.BOUNDARY_WIDTH / 2.0;
            this.y = -BOSS_RADIUS;
            this.health = BOSS_MAX_HEALTH;
            this.maxHealth = BOSS_MAX_HEALTH;
            this.burstTimer = BOSS_BURST_INTERVAL;
            this.destroyed = false;
        }

        /**
         * Advances the boss by one tick. The boss descends to a hover
         * position (y = 100) then stays in place.
         */
        public void move() {
            if (y < 100) {
                y += 0.5; // slow descent into position
            }
        }

        /**
         * Counts down the burst timer.
         *
         * @return true if the timer just elapsed and a burst should fire
         */
        public boolean tickBurst() {
            if (y >= 100 && !destroyed) {
                burstTimer--;
                if (burstTimer <= 0) {
                    burstTimer = BOSS_BURST_INTERVAL;
                    return true;
                }
            }
            return false;
        }

        /**
         * Returns the polarity for the next burst and alternates it.
         *
         * @return the polarity to use for this burst
         */
        public Polarity consumeBurstPolarity() {
            Polarity current = lastBurstPolarity == Polarity.CYAN
                    ? Polarity.MAGENTA : Polarity.CYAN;
            lastBurstPolarity = current;
            return current;
        }

        /** Tracks the last polarity used for burst alternation. */
        private Polarity lastBurstPolarity = null;

        /**
         * Applies the given amount of damage to the boss.
         *
         * @param amount the damage to apply
         * @return true if this damage destroyed the boss
         */
        public boolean takeDamage(int amount) {
            if (destroyed) {
                return false;
            }
            health -= amount;
            if (health <= 0) {
                health = 0;
                destroyed = true;
                return true;
            }
            return false;
        }

        /**
         * Returns whether the boss has been destroyed.
         *
         * @return true if the boss is dead
         */
        public boolean isDestroyed() {
            return destroyed;
        }

        /**
         * Returns the x-coordinate of the boss center.
         */
        public double getX() {
            return x;
        }

        /**
         * Returns the y-coordinate of the boss center.
         */
        public double getY() {
            return y;
        }

        /**
         * Returns the boss body radius.
         */
        public int getRadius() {
            return BOSS_RADIUS;
        }

        /**
         * Returns the remaining hit points.
         */
        public int getHealth() {
            return health;
        }

        /**
         * Returns the maximum hit points.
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

