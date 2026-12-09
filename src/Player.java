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

    /** The x-coordinate of the player's top-left corner. */
    private int x;

    /** The y-coordinate of the player's top-left corner. */
    private int y;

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

    /**
     * Creates a new Player at the specified position with default dimensions.
     *
     * @param x the initial x-coordinate (top-left corner)
     * @param y the initial y-coordinate (top-left corner)
     */
    public Player(int x, int y) {
        this.x = x;
        this.y = y;
        this.width = DEFAULT_WIDTH;
        this.height = DEFAULT_HEIGHT;
        this.lives = DEFAULT_LIVES;
        this.absorbedEnergy = MIN_ABSORBED_ENERGY;
        this.activePolarity = Polarity.CYAN;
        this.overdriveTimer = 0;
    }

    /**
     * Creates a new Player at the center-bottom of the playable area
     * with default dimensions and starting values.
     */
    public Player() {
        this.x = (BOUNDARY_WIDTH - DEFAULT_WIDTH) / 2;
        this.y = BOUNDARY_HEIGHT - DEFAULT_HEIGHT - 50;
        this.width = DEFAULT_WIDTH;
        this.height = DEFAULT_HEIGHT;
        this.lives = DEFAULT_LIVES;
        this.absorbedEnergy = MIN_ABSORBED_ENERGY;
        this.activePolarity = Polarity.CYAN;
        this.overdriveTimer = 0;
    }

    // --- Getters ---

    /**
     * Returns the x-coordinate of the player's top-left corner.
     *
     * @return the x position
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the y-coordinate of the player's top-left corner.
     *
     * @return the y position
     */
    public int getY() {
        return y;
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
     *
     * @param x the new x-coordinate
     */
    public void setX(int x) {
        this.x = clampX(x);
    }

    /**
     * Sets the y-coordinate and clamps it within the playable boundary.
     *
     * @param y the new y-coordinate
     */
    public void setY(int y) {
        this.y = clampY(y);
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
     * Moves the player by the specified delta and clamps to the playable boundary.
     *
     * @param dx the horizontal movement (positive = right, negative = left)
     * @param dy the vertical movement (positive = down, negative = up)
     */
    public void move(int dx, int dy) {
        this.x = clampX(this.x + dx);
        this.y = clampY(this.y + dy);
    }

    /**
     * Clamps the x-coordinate so the player stays within the playable boundary.
     *
     * @param x the x-coordinate to clamp
     * @return the clamped x-coordinate
     */
    private int clampX(int x) {
        return Math.max(0, Math.min(BOUNDARY_WIDTH - width, x));
    }

    /**
     * Clamps the y-coordinate so the player stays within the playable boundary.
     *
     * @param y the y-coordinate to clamp
     * @return the clamped y-coordinate
     */
    private int clampY(int y) {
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
     * Reduces the player's lives by one.
     *
     * @return true if the player still has lives remaining, false if game over
     */
    public boolean takeDamage() {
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
}
