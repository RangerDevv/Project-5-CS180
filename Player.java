/**
 * Represents the player's ship in the game.
 * The player has a position, dimensions, lives, absorbed energy,
 * and an active polarity that determines which enemy bullets are absorbed.
 *
 * <p>The playable area is 600 units wide and 800 units tall.</p>
 *
 * @author Purdue CS
 * @version December 3, 2026
 */
public class Player {

    /** The width of the playable area in pixels. */
    public static final int BOUNDARY_WIDTH = 600;

    /** The height of the playable area in pixels. */
    public static final int BOUNDARY_HEIGHT = 800;

    /** The default number of lives the player starts with. */
    public static final int DEFAULT_LIVES = 3;

    /** The default width of the player ship. */
    public static final int DEFAULT_WIDTH = 32;

    /** The default height of the player ship. */
    public static final int DEFAULT_HEIGHT = 32;

    /** The maximum amount of absorbed energy the player can hold. */
    public static final int MAX_ABSORBED_ENERGY = 100;

    /** The minimum amount of absorbed energy. */
    public static final int MIN_ABSORBED_ENERGY = 0;

    /**
     * Duration of overdrive mode, in update ticks. Overdrive triggers
     * automatically whenever absorbing bullets fills the energy meter,
     * drains the meter, and temporarily empowers the player's shots.
     */
    public static final int OVERDRIVE_DURATION = 300;

    /**
     * Duration of a shield, in update ticks. While a shield is active the
     * player absorbs the next hit without losing a life.
     */
    public static final int SHIELD_DURATION = 360;

    /** Horizontal thrust acceleration (pixels per tick per tick). */
    public static final double THRUST_ACCEL = 0.45;

    /** Vertical thrust acceleration (pixels per tick per tick). */
    public static final double THRUST_ACCEL_Y = 0.45;

    /** Velocity damping factor applied each tick (1.0 = no friction). */
    public static final double FRICTION = 0.92;

    /** Maximum horizontal speed in pixels per tick. */
    public static final double MAX_SPEED_X = 6.0;

    /** Maximum vertical speed in pixels per tick. */
    public static final double MAX_SPEED_Y = 6.0;

    /** Pixel-precision x position (top-left corner). */
    private double px;

    /** Pixel-precision y position (top-left corner). */
    private double py;

    /** Current horizontal velocity in pixels per tick. */
    private double vx;

    /** Current vertical velocity in pixels per tick. */
    private double vy;

    /** The width of the player's hitbox. */
    private int width;

    /** The height of the player's hitbox. */
    private int height;

    /** The number of remaining lives. */
    private int lives;

    /** The absorbed energy meter (0 to 100). */
    private int absorbedEnergy;

    /** The current polarity of the player's ship. */
    private Polarity activePolarity;

    /** Remaining ticks of overdrive mode (0 when inactive). */
    private int overdriveTimer;

    /** Remaining ticks of the shield (0 when not shielded). */
    private int shieldTimer;

    /**
     * Creates a new Player at the specified position with default dimensions.
     *
     * @param x the initial x-coordinate (top-left corner)
     * @param y the initial y-coordinate (top-left corner)
     */
    public Player(int x, int y) {
        this.px = x;
        this.py = y;
        this.vx = 0;
        this.vy = 0;
        this.width = DEFAULT_WIDTH;
        this.height = DEFAULT_HEIGHT;
        this.lives = DEFAULT_LIVES;
        this.absorbedEnergy = MIN_ABSORBED_ENERGY;
        this.activePolarity = Polarity.CYAN;
        this.overdriveTimer = 0;
        this.shieldTimer = 0;
    }

    /**
     * Creates a new Player at the center-bottom of the playable area
     * with default dimensions and starting values.
     */
    public Player() {
        this.px = (BOUNDARY_WIDTH - DEFAULT_WIDTH) / 2.0;
        this.py = BOUNDARY_HEIGHT - DEFAULT_HEIGHT - 50;
        this.vx = 0;
        this.vy = 0;
        this.width = DEFAULT_WIDTH;
        this.height = DEFAULT_HEIGHT;
        this.lives = DEFAULT_LIVES;
        this.absorbedEnergy = MIN_ABSORBED_ENERGY;
        this.activePolarity = Polarity.CYAN;
        this.overdriveTimer = 0;
        this.shieldTimer = 0;
    }

    // --- Getters ---

    /**
     * Returns the x-coordinate of the player's top-left corner.
     *
     * @return the x position
     */
    public int getX() {
        return (int) px;
    }

    /**
     * Returns the y-coordinate of the player's top-left corner.
     *
     * @return the y position
     */
    public int getY() {
        return (int) py;
    }

    /**
     * Returns the width of the player's hitbox.
     *
     * @return the width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the height of the player's hitbox.
     *
     * @return the height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Returns the number of remaining lives.
     *
     * @return the lives count
     */
    public int getLives() {
        return lives;
    }

    /**
     * Returns the current absorbed energy level.
     *
     * @return the absorbed energy (0 to 100)
     */
    public int getAbsorbedEnergy() {
        return absorbedEnergy;
    }

    /**
     * Returns the current active polarity of the player.
     *
     * @return the active polarity
     */
    public Polarity getActivePolarity() {
        return activePolarity;
    }

    // --- Setters ---

    /**
     * Sets the x-coordinate and clamps it within the playable boundary.
     * Also zeroes horizontal velocity.
     *
     * @param x the new x-coordinate
     */
    public void setX(int x) {
        this.px = clampX(x);
        this.vx = 0;
    }

    /**
     * Sets the y-coordinate and clamps it within the playable boundary.
     * Also zeroes vertical velocity.
     *
     * @param y the new y-coordinate
     */
    public void setY(int y) {
        this.py = clampY(y);
        this.vy = 0;
    }

    /**
     * Sets the width of the player's hitbox.
     *
     * @param width the new width (must be positive)
     */
    public void setWidth(int width) {
        if (width > 0) {
            this.width = width;
        }
    }

    /**
     * Sets the height of the player's hitbox.
     *
     * @param height the new height (must be positive)
     */
    public void setHeight(int height) {
        if (height > 0) {
            this.height = height;
        }
    }

    /**
     * Sets the absorbed energy level, clamped to [0, 100].
     *
     * @param absorbedEnergy the new energy level
     */
    public void setAbsorbedEnergy(int absorbedEnergy) {
        this.absorbedEnergy = Math.max(MIN_ABSORBED_ENERGY,
                Math.min(MAX_ABSORBED_ENERGY, absorbedEnergy));
    }

    /**
     * Sets the number of remaining lives, clamped to a minimum of zero.
     *
     * @param lives the new lives count
     */
    public void setLives(int lives) {
        this.lives = Math.max(0, lives);
    }

    /**
     * Sets the active polarity.
     *
     * @param activePolarity the new polarity
     */
    public void setActivePolarity(Polarity activePolarity) {
        this.activePolarity = activePolarity;
    }

    // --- Movement Methods ---

    /**
     * Applies thrust in the given direction, adding to the ship's velocity.
     * This is called each frame with the current input direction.
     *
     * @param dirX horizontal direction (-1, 0, or 1)
     * @param dirY vertical direction (-1, 0, or 1)
     */
    public void applyThrust(int dirX, int dirY) {
        vx += dirX * THRUST_ACCEL;
        vy += dirY * THRUST_ACCEL_Y;
    }

    /**
     * Advances the ship's physics by one tick: applies friction,
     * clamps velocity, integrates position, and bounces off walls.
     */
    public void updatePhysics() {
        // Apply friction (simulates space drag for game feel).
        vx *= FRICTION;
        vy *= FRICTION;

        // Stop tiny residual velocities to prevent jitter.
        if (Math.abs(vx) < 0.01) vx = 0;
        if (Math.abs(vy) < 0.01) vy = 0;

        // Clamp to max speed.
        vx = Math.max(-MAX_SPEED_X, Math.min(MAX_SPEED_X, vx));
        vy = Math.max(-MAX_SPEED_Y, Math.min(MAX_SPEED_Y, vy));

        // Integrate position.
        px += vx;
        py += vy;

        // Bounce off boundaries (zero-gravity feel: ship stops at wall).
        if (px < 0) {
            px = 0;
            vx = 0;
        } else if (px > BOUNDARY_WIDTH - width) {
            px = BOUNDARY_WIDTH - width;
            vx = 0;
        }
        if (py < 0) {
            py = 0;
            vy = 0;
        } else if (py > BOUNDARY_HEIGHT - height) {
            py = BOUNDARY_HEIGHT - height;
            vy = 0;
        }
    }

    /**
     * Returns the current horizontal velocity.
     *
     * @return vx in pixels per tick
     */
    public double getVx() {
        return vx;
    }

    /**
     * Returns the current vertical velocity.
     *
     * @return vy in pixels per tick
     */
    public double getVy() {
        return vy;
    }

    /**
     * Zeroes both velocity components.
     */
    public void zeroVelocity() {
        vx = 0;
        vy = 0;
    }

    /**
     * Clamps the x-coordinate so the player stays within the playable boundary.
     *
     * @param x the x-coordinate to clamp
     * @return the clamped x-coordinate
     */
    private double clampX(int x) {
        return Math.max(0, Math.min(BOUNDARY_WIDTH - width, x));
    }

    /**
     * Clamps the y-coordinate so the player stays within the playable boundary.
     *
     * @param y the y-coordinate to clamp
     * @return the clamped y-coordinate
     */
    private double clampY(int y) {
        return Math.max(0, Math.min(BOUNDARY_HEIGHT - height, y));
    }

    // --- Polarity Methods ---

    /**
     * Toggles the active polarity between CYAN and MAGENTA.
     * If currently CYAN, switches to MAGENTA, and vice versa.
     */
    public void togglePolarity() {
        if (activePolarity == Polarity.CYAN) {
            activePolarity = Polarity.MAGENTA;
        } else {
            activePolarity = Polarity.CYAN;
        }
    }

    // --- Combat Methods ---

    /**
     * Absorbs a specified amount of energy from a matching-polarity bullet.
     * The absorbed energy is clamped to [0, 100].
     *
     * <p>If absorbing fills the meter (and overdrive is not already
     * active), overdrive mode triggers: the meter drains to zero and
     * the player enters a temporary powered-up state lasting
     * {@link #OVERDRIVE_DURATION} ticks.</p>
     *
     * @param amount the energy to absorb
     */
    public void absorbEnergy(int amount) {
        setAbsorbedEnergy(this.absorbedEnergy + amount);
        if (!isOverdrive() && isEnergyFull()) {
            this.overdriveTimer = OVERDRIVE_DURATION;
            this.absorbedEnergy = MIN_ABSORBED_ENERGY;
        }
    }

    /**
     * Applies a hit to the player. If a shield is active the shield
     * absorbs the hit and no life is lost; otherwise one life is removed.
     *
     * @return true if the player still has lives remaining, false if game over
     */
    public boolean takeDamage() {
        if (shieldTimer > 0) {
            // The shield absorbs the hit and is consumed.
            shieldTimer = 0;
            return true;
        }
        lives--;
        return lives > 0;
    }

    /**
     * Returns whether the player is still alive.
     *
     * @return true if lives > 0
     */
    public boolean isAlive() {
        return lives > 0;
    }

    /**
     * Returns whether the energy meter is full.
     *
     * @return true if absorbed energy is at maximum
     */
    public boolean isEnergyFull() {
        return absorbedEnergy >= MAX_ABSORBED_ENERGY;
    }

    // --- Overdrive Methods ---

    /**
     * Returns whether overdrive mode is currently active. While active,
     * the player's shots are faster and deal more damage.
     *
     * @return true if the overdrive timer is running
     */
    public boolean isOverdrive() {
        return overdriveTimer > 0;
    }

    /**
     * Returns the remaining duration of overdrive mode.
     *
     * @return ticks left in overdrive (0 when inactive)
     */
    public int getOverdriveTimer() {
        return overdriveTimer;
    }

    /**
     * Counts the overdrive timer down by one tick. Does nothing when
     * overdrive is inactive.
     */
    public void tickOverdrive() {
        if (overdriveTimer > 0) {
            overdriveTimer--;
        }
    }

    /**
     * Cancels overdrive mode and empties the energy meter.
     */
    public void clearOverdrive() {
        overdriveTimer = 0;
        absorbedEnergy = MIN_ABSORBED_ENERGY;
    }

    // --- Shield Methods ---

    /**
     * Activates (or refreshes) the player's shield for
     * {@link #SHIELD_DURATION} ticks.
     */
    public void activateShield() {
        shieldTimer = SHIELD_DURATION;
    }

    /**
     * Returns whether the shield is currently active.
     *
     * @return true if the shield timer is running
     */
    public boolean isShielded() {
        return shieldTimer > 0;
    }

    /**
     * Returns the remaining shield duration in ticks (0 when inactive).
     *
     * @return ticks left on the shield
     */
    public int getShieldTimer() {
        return shieldTimer;
    }

    /**
     * Counts the shield timer down by one tick. Does nothing when
     * the shield is inactive.
     */
    public void tickShield() {
        if (shieldTimer > 0) {
            shieldTimer--;
        }
    }

    /**
     * Cancels the shield.
     */
    public void clearShield() {
        shieldTimer = 0;
    }
}
