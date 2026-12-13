import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

public class GameModelTest {
    private GameModel model;

    @BeforeEach
    public void setUp() {
        model = new GameModel();
    }

    @Test
    public void testPlayerStartsWithThreeLives() {
        assertEquals(Player.DEFAULT_LIVES,
                model.getPlayer().getLives());
        assertTrue(model.getPlayer().isAlive());
    }

    @Test
    public void testPolarityToggleChangesPolarity() {
        assertEquals(Polarity.CYAN,
                model.getPlayer().getActivePolarity());

        model.handlePolarityToggle();

        assertEquals(Polarity.MAGENTA,
                model.getPlayer().getActivePolarity());
    }

    @Test
    public void testPlayerMovementUpdatesPosition() {
        Player player = model.getPlayer();
        int startX = player.getX();

        model.handleMovement(-1, 0);
        model.update();

        assertTrue(player.getX() < startX);
    }

    @Test
    public void testPlayerCannotLeaveLeftBoundary() {
        Player player = model.getPlayer();
        player.setX(-100);
        model.update();

        assertEquals(0, player.getX());
    }

    @Test
    public void testPlayerShootCreatesBullet() {
        model.handleShoot();

        assertEquals(1, model.getPlayerBullets().size());
        assertEquals(Polarity.CYAN,
                model.getPlayerBullets().get(0).getPolarity());
    }

    @Test
    public void testShootCooldownPreventsInstantRapidFire() {
        model.handleShoot();
        model.handleShoot();

        assertEquals(1, model.getPlayerBullets().size());
    }

    @Test
    public void testMatchingEnemyBulletIsAbsorbed() {
        Player player = model.getPlayer();
        model.getEnemyBullets().add(new GameModel.Bullet(
                player.getX() + player.getWidth() / 2.0,
                player.getY() + player.getHeight() / 2.0,
                0, 5, GameModel.ENEMY_BULLET_RADIUS,
                Polarity.CYAN, false));

        int startingScore = model.getScore();
        model.update();

        assertTrue(player.getAbsorbedEnergy() > 0);
        assertEquals(startingScore + GameModel.ABSORB_SCORE,
                model.getScore());
        assertTrue(model.getEnemyBullets().isEmpty());
    }

    @Test
    public void testOppositeEnemyBulletDealsDamage() {
        Player player = model.getPlayer();
        model.getEnemyBullets().add(new GameModel.Bullet(
                player.getX() + player.getWidth() / 2.0,
                player.getY() + player.getHeight() / 2.0,
                0, 5, GameModel.ENEMY_BULLET_RADIUS,
                Polarity.MAGENTA, false));

        model.update();

        assertEquals(Player.DEFAULT_LIVES - 1,
                player.getLives());
        assertTrue(model.getEnemyBullets().isEmpty());
    }

    @Test
    public void testMatchingPlayerBulletDamagesEnemy() {
        GameModel.Enemy enemy = new GameModel.Enemy(
                300, 300, 20, Polarity.CYAN, 2, 0, 0, 100);
        model.getEnemies().add(enemy);
        model.getPlayerBullets().add(new GameModel.Bullet(
                300, 300, 0, -10, GameModel.PLAYER_BULLET_RADIUS,
                Polarity.CYAN, true));

        model.update();

        assertEquals(1, enemy.getHealth());
    }

    @Test
    public void testOppositePlayerBulletDoesNotDamageEnemy() {
        GameModel.Enemy enemy = new GameModel.Enemy(
                300, 300, 20, Polarity.MAGENTA, 2, 0, 0, 100);
        model.getEnemies().add(enemy);
        model.getPlayerBullets().add(new GameModel.Bullet(
                300, 300, 0, -10, GameModel.PLAYER_BULLET_RADIUS,
                Polarity.CYAN, true));

        model.update();

        assertEquals(2, enemy.getHealth());
        assertTrue(model.getEnemies().contains(enemy));
    }

    @Test
    public void testDestroyingEnemyAddsScore() {
        GameModel.Enemy enemy = new GameModel.Enemy(
                300, 300, 20, Polarity.CYAN, 1, 0, 0, 100);
        model.getEnemies().add(enemy);
        model.getPlayerBullets().add(new GameModel.Bullet(
                300, 300, 0, -10, GameModel.PLAYER_BULLET_RADIUS,
                Polarity.CYAN, true));

        model.update();

        assertEquals(GameModel.ENEMY_KILL_SCORE,
                model.getScore());
        assertTrue(model.getEnemies().isEmpty());
    }

    @Test
    public void testPlayerAndEnemyBulletsDestroyEachOther() {
        model.getPlayerBullets().add(new GameModel.Bullet(
                300, 103, 0, -10, GameModel.PLAYER_BULLET_RADIUS,
                Polarity.CYAN, true));
        model.getEnemyBullets().add(new GameModel.Bullet(
                300, 97, 0, 5, GameModel.ENEMY_BULLET_RADIUS,
                Polarity.MAGENTA, false));

        model.update();

        assertTrue(model.getPlayerBullets().isEmpty());
        assertTrue(model.getEnemyBullets().isEmpty());
        assertTrue(model.getScore() >= GameModel.BULLET_KILL_SCORE);
    }

    @Test
    public void testMeteorCanBeDestroyedByAnyPolarity() {
        model.getMeteors().add(new GameModel.Meteor(
                300, 200, 15, 1, 0, 2));
        model.getPlayerBullets().add(new GameModel.Bullet(
                300, 200, 0, -10, GameModel.PLAYER_BULLET_RADIUS,
                Polarity.MAGENTA, true));

        model.update();

        assertEquals(GameModel.METEOR_KILL_SCORE,
                model.getScore());
        assertTrue(model.getMeteors().isEmpty());
    }

    @Test
    public void testEnemyReversesAtSideBoundary() {
        GameModel.Enemy enemy = new GameModel.Enemy(
                Player.BOUNDARY_WIDTH - 18, 300, 20,
                Polarity.CYAN, 4, 2, 0, 100);
        model.getEnemies().add(enemy);

        model.update();

        assertTrue(enemy.getX() <= Player.BOUNDARY_WIDTH);
    }

    @Test
    public void testEnoughAbsorbedEnergyTriggersOverdrive() {
        model.getPlayer().absorbEnergy(Player.MAX_ABSORBED_ENERGY);

        assertTrue(model.getPlayer().isOverdrive());
        assertEquals(0, model.getPlayer().getAbsorbedEnergy());
    }

    @Test
    public void testOverdriveUsesFastShotAndExtraDamage() {
        model.getPlayer().absorbEnergy(Player.MAX_ABSORBED_ENERGY);
        model.handleShoot();

        assertEquals(1, model.getPlayerBullets().size());
        GameModel.Bullet bullet = model.getPlayerBullets().get(0);

        assertEquals(GameModel.OVERDRIVE_BULLET_SPEED,
                (int) bullet.getVy());
        assertEquals(GameModel.OVERDRIVE_BULLET_DAMAGE,
                bullet.getDamage());
    }

    @Test
    public void testOverdriveTimerExpires() {
        model.getPlayer().absorbEnergy(Player.MAX_ABSORBED_ENERGY);

        for (int i = 0; i < Player.OVERDRIVE_DURATION; i++) {
            model.getPlayer().tickOverdrive();
        }

        assertFalse(model.getPlayer().isOverdrive());
    }

    @Test
    public void testBossSpawnsAtScoreThreshold() {
        setPrivateInt(model, "score", GameModel.BOSS_SPAWN_SCORE);

        model.update();

        assertNotNull(model.getBoss());
        assertTrue(model.isBossActive());
    }

    @Test
    public void testBossDamageAndVictory() throws Exception {
        GameModel.Boss boss = new GameModel.Boss();
        setPrivateInt(boss, "health", 1);
        setPrivateDouble(boss, "y", 100);
        setPrivateField(model, "boss", boss);

        model.getPlayerBullets().add(new GameModel.Bullet(
                boss.getX(), boss.getY(), 0, 0,
                GameModel.PLAYER_BULLET_RADIUS, Polarity.CYAN, true));

        model.update();

        assertEquals(GameModel.GameState.WIN, model.getState());
        assertNull(model.getBoss());
    }

    @Test
    public void testGameOverAfterFinalLifeIsLost() {
        model.getPlayer().setLives(1);
        Player player = model.getPlayer();

        model.getEnemyBullets().add(new GameModel.Bullet(
                player.getX() + player.getWidth() / 2.0,
                player.getY() + player.getHeight() / 2.0,
                0, 5, GameModel.ENEMY_BULLET_RADIUS,
                Polarity.MAGENTA, false));

        model.update();

        assertFalse(player.isAlive());
        assertEquals(GameModel.GameState.GAME_OVER,
                model.getState());
    }

    @Test
    public void testResetRestoresFreshGameState() {
        model.getPlayer().setLives(1);
        model.getPlayer().setAbsorbedEnergy(100);
        model.handleShoot();
        model.getEnemies().add(new GameModel.Enemy(
                100, 100, 20, Polarity.CYAN, 4, 1, 1, 100));

        model.resetGame();

        assertEquals(GameModel.GameState.PLAYING, model.getState());
        assertEquals(0, model.getScore());
        assertEquals(Player.DEFAULT_LIVES,
                model.getPlayer().getLives());
        assertEquals(0, model.getPlayer().getAbsorbedEnergy());
        assertTrue(model.getPlayerBullets().isEmpty());
        assertTrue(model.getEnemyBullets().isEmpty());
        assertTrue(model.getEnemies().isEmpty());
        assertTrue(model.getMeteors().isEmpty());
    }

    @Test
    public void testStageAdvancesWithFrameCount() throws Exception {
        setPrivateInt(model, "frameCount", 1200);

        assertEquals(2, model.getStage());
    }

    @Test
    public void testShieldPickupIsCollectedWhenPlayerTouchesIt()
            throws Exception {
        Player player = model.getPlayer();
        // Park the player at a known location.
        player.setX(100);
        player.setY(300);

        // Spawn a shield pickup directly on top of the player.
        model.spawnShieldPickup();
        // Move the pickup into the player's rect.
        GameModel.ShieldPickup sp =
                model.getShieldPickups().get(0);
        setPrivateDouble(sp, "x", player.getX() + player.getWidth() / 2.0);
        setPrivateDouble(sp, "y", player.getY() + player.getHeight() / 2.0);

        int scoreBefore = model.getScore();
        model.update();

        // The pickup should have been collected: shield active, score up.
        assertTrue(player.isShielded(),
                "shield should be active after touching pickup");
        assertEquals(scoreBefore + GameModel.SHIELD_PICKUP_SCORE,
                model.getScore());
        assertTrue(model.getShieldPickups().isEmpty(),
                "pickup should be removed after collection");
    }

    @Test
    public void testShieldAbsorbsOneHit() {
        Player player = model.getPlayer();
        player.activateShield();
        assertTrue(player.isShielded());
        boolean alive = player.takeDamage();
        assertTrue(alive);
        assertFalse(player.isShielded(),
                "shield should be consumed by a hit");
        assertEquals(Player.DEFAULT_LIVES, player.getLives(),
                "no life should be lost while shielded");
    }

    private static void setPrivateInt(Object target,
                                      String fieldName,
                                      int value) throws RuntimeException {
        try {
            setPrivateField(target, fieldName, value);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void setPrivateDouble(Object target,
                                         String fieldName,
                                         double value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.setDouble(target, value);
    }

    private static void setPrivateField(Object target,
                                        String fieldName,
                                        Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}