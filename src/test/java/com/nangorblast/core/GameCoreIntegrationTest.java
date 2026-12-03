package com.nangorblast.core;

import com.nangorblast.entity.bomb.BombType;
import com.nangorblast.entity.enemy.AttackPattern;
import com.nangorblast.entity.enemy.Bite;
import com.nangorblast.entity.enemy.BossEnemy;
import com.nangorblast.entity.enemy.BossPhase;
import com.nangorblast.entity.enemy.ChaseEnemy;
import com.nangorblast.entity.enemy.Draco;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.enemy.EnemyState;
import com.nangorblast.entity.enemy.FireBreath;
import com.nangorblast.entity.enemy.Swoop;
import com.nangorblast.entity.enemy.WingGust;
import com.nangorblast.entity.player.Player;
import com.nangorblast.event.EventBus;
import com.nangorblast.event.GameEvent;
import com.nangorblast.exception.InvalidMenuInputException;
import com.nangorblast.input.Command;
import com.nangorblast.score.ScoreManager;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit & Integration Test JUnit 5 untuk Domain Orang 1 (Game Core, Input, Score, Concurrency, Flow).
 * PIC: Kyan Saktya Diraya (18224105)
 */
class GameCoreIntegrationTest {

    private static final String MAP_PATH = "config/map_a.txt";

    @Test
    @DisplayName("F00.1 & F00.2: Inisialisasi GameEngine memuat map, entitas, skor=0, timer=300, state=PLAYING")
    void testGameInitialization() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        assertEquals(GameState.MENU, engine.getState());

        engine.initializeGame();

        assertEquals(GameState.PLAYING, engine.getState());
        assertNotNull(engine.getCurrentMap());
        assertNotNull(engine.getPlayer());
        assertEquals(new Position(1, 1), engine.getPlayer().getPosition());
        assertEquals(6, engine.getEnemies().size()); // 5 Normal Enemy + 1 Boss Draco
        assertTrue(engine.getBombs().isEmpty());
        assertTrue(engine.getExplosions().isEmpty());
        assertFalse(engine.getBlocks().isEmpty());
        assertEquals(0, engine.getScore());
        assertEquals(300, engine.getTimeRemaining());
    }

    @Test
    @DisplayName("F00.4: Restart mengembalikan skor, timer, nyawa, dan posisi pemain ke kondisi awal")
    void testRestartResetsAllState() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        engine.initializeGame();

        engine.processCommand(Command.MOVE_RIGHT);
        engine.processCommand(Command.PLACE_BOMB);
        engine.getPlayer().takeDamage(1);
        engine.getScoreManager().addNormalEnemyKill();
        engine.getTimer().setSecondsRemaining(180);

        assertEquals(new Position(1, 2), engine.getPlayer().getPosition());
        assertEquals(2, engine.getPlayer().getLives());
        assertEquals(100, engine.getScore());
        assertEquals(1, engine.getBombs().size());

        engine.restartImmediate();

        assertEquals(GameState.PLAYING, engine.getState());
        assertEquals(new Position(1, 1), engine.getPlayer().getPosition());
        assertEquals(3, engine.getPlayer().getLives());
        assertEquals(0, engine.getScore());
        assertEquals(300, engine.getTimeRemaining());
        assertTrue(engine.getBombs().isEmpty());
    }

    @Test
    @DisplayName("F08 & EventBus: Perhitungan skor kill musuh, boss, dan bonus WIN")
    void testScoreManagerAndEventBus() {
        EventBus<GameEvent> bus = new EventBus<>();
        ScoreManager sm = new ScoreManager();
        AtomicInteger eventCount = new AtomicInteger(0);

        bus.subscribe(sm::onGameEvent);
        bus.subscribe(e -> eventCount.incrementAndGet());

        bus.publish(new GameEvent.EnemyDefeated(ScoreManager.SCORE_NORMAL_ENEMY));
        bus.publish(new GameEvent.EnemyDefeated(ScoreManager.SCORE_NORMAL_ENEMY));
        bus.publish(new GameEvent.BossDefeated(ScoreManager.SCORE_BOSS));

        assertEquals(3, eventCount.get());
        assertEquals(700, sm.getScore());

        // Bonus WIN: 2 nyawa * 100 + 120 detik * 10 = 200 + 1200 = 1400 -> total 2100
        sm.applyWinBonus(2, 120);
        assertEquals(2100, sm.getScore());

        // Idempotent: pemanggilan kedua tidak menggandakan bonus
        sm.applyWinBonus(2, 120);
        assertEquals(2100, sm.getScore());
    }

    @Test
    @DisplayName("F09.1.2: Input menu yang tidak valid melempar InvalidMenuInputException")
    void testInvalidMenuInputThrowsException() {
        GameEngine engine = new GameEngine(MAP_PATH, false);

        assertThrows(InvalidMenuInputException.class,
                () -> engine.resolveMenuAction(Command.INVALID));
        assertThrows(InvalidMenuInputException.class,
                () -> engine.resolveMenuAction(Command.PLACE_BOMB));
    }

    @Test
    @DisplayName("F09.5: Pause dan Resume mengubah GameState serta menghentikan sementara GameTimer")
    void testPauseAndResume() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        engine.initializeGame();

        engine.pause();
        assertEquals(GameState.PAUSED, engine.getState());
        assertTrue(engine.getTimer().isPaused());

        // Saat PAUSED, perintah gerak harus diabaikan
        Position posBefore = engine.getPlayer().getPosition();
        engine.processCommand(Command.MOVE_RIGHT);
        assertEquals(posBefore, engine.getPlayer().getPosition());

        engine.resume();
        assertEquals(GameState.PLAYING, engine.getState());
        assertFalse(engine.getTimer().isPaused());

        engine.processCommand(Command.MOVE_RIGHT);
        assertEquals(new Position(1, 2), engine.getPlayer().getPosition());
    }

    @Test
    @DisplayName("F09.4: Kondisi WIN tercapai saat semua musuh & Draco kalah dan Player menginjak Exit")
    void testWinConditionAndScoreCalculation() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        engine.initializeGame();
        engine.getTimer().setSecondsRemaining(200);

        // Kalahkan seluruh Normal Enemy dan Boss Draco
        for (Enemy enemy : engine.getEnemies()) {
            if (enemy instanceof Draco draco) {
                // Picu siklus Fire Breath (warning 1s -> aktif 1s) agar Draco menjadi vulnerable lalu beri damage
                draco.startWarning(new FireBreath(), engine.getPlayer(), engine.getCurrentMap());
                draco.step(1.05, engine.getPlayer(), engine.getCurrentMap()); // warning -> attacking
                draco.step(1.05, engine.getPlayer(), engine.getCurrentMap()); // attacking -> vulnerable (4s)
                assertTrue(draco.isVulnerable());
                draco.takeDamage(BossEnemy.DEFAULT_MAX_HEALTH);
            } else {
                enemy.takeDamage(10);
            }
            assertFalse(enemy.isAlive());
        }

        engine.updateWorldTick(0.05);
        // 5 normal * 100 + 1 boss * 500 = 1000, belum WIN karena belum di Exit
        assertEquals(1000, engine.getScore());
        assertEquals(GameState.PLAYING, engine.getState());

        // Hancurkan penghalang sepanjang baris 1 agar Player bisa berjalan ke Exit (1, 12)
        engine.getCurrentMap().destroyBlock(new Position(1, 4), BombType.PUMPED);
        engine.getCurrentMap().destroyBlock(new Position(1, 8), BombType.PUMPED);

        for (int step = 0; step < 11; step++) {
            engine.processCommand(Command.MOVE_RIGHT);
            engine.updateWorldTick(0.3);
        }

        assertEquals(engine.getCurrentMap().getExitPosition(), engine.getPlayer().getPosition());
        assertEquals(GameState.WIN, engine.getState());
        // Skor akhir = 1000 + (3 nyawa * 100) + (200 detik * 10) = 3300
        assertEquals(3300, engine.getScore());
    }

    @Test
    @DisplayName("F09.4: Kondisi LOSE tercapai tanpa bonus waktu/nyawa saat nyawa habis")
    void testLoseConditionWhenLivesDepleted() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        engine.initializeGame();
        engine.getScoreManager().addNormalEnemyKill();

        // Kehilangan 3 nyawa berturut-turut melewati jeda respawn (0.5s) + invulnerability (1.5s)
        engine.getPlayer().takeDamage(1);
        engine.updateWorldTick(0.6);
        engine.updateWorldTick(1.6);

        engine.getPlayer().takeDamage(1);
        engine.updateWorldTick(0.6);
        engine.updateWorldTick(1.6);

        engine.getPlayer().takeDamage(1);
        engine.updateWorldTick(0.05);

        assertTrue(engine.getPlayer().isDead());
        assertEquals(GameState.LOSE, engine.getState());
        assertEquals(100, engine.getScore()); // Tidak ada bonus WIN
    }

    @Test
    @DisplayName("F05.3.2: Draco hanya vulnerable setelah FireBreath & Swoop, berubah di Fase 2, dan tidak mengulang serangan berturut-turut")
    void testDracoSpecCompliance() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        engine.initializeGame();

        Draco draco = new Draco(new Position(7, 10));
        Player dummyPlayer = new Player(new Position(7, 8));

        // 1. WingGust TIDAK membuat Draco vulnerable
        WingGust wingGust = new WingGust();
        Set<Position> wgPhase1 = wingGust.computeTargetTiles(draco, Direction.LEFT, dummyPlayer.getPosition(), engine.getCurrentMap());
        draco.startWarning(wingGust, dummyPlayer, engine.getCurrentMap());
        draco.step(1.05, dummyPlayer, engine.getCurrentMap());
        draco.step(1.05, dummyPlayer, engine.getCurrentMap());
        assertFalse(draco.isVulnerable(), "Draco tidak boleh vulnerable setelah WingGust");

        // 2. Bite TIDAK membuat Draco vulnerable
        Bite bite = new Bite();
        draco.startWarning(bite, dummyPlayer, engine.getCurrentMap());
        draco.step(1.05, dummyPlayer, engine.getCurrentMap());
        draco.step(0.80, dummyPlayer, engine.getCurrentMap());
        assertFalse(draco.isVulnerable(), "Draco tidak boleh vulnerable setelah Bite");

        // 3. Swoop memindahkan Draco menuju target dan membuat Draco vulnerable
        Swoop swoop = new Swoop();
        assertTrue(swoop.canUse(draco, dummyPlayer, engine.getCurrentMap()));
        draco.startWarning(swoop, dummyPlayer, engine.getCurrentMap());
        draco.step(1.05, dummyPlayer, engine.getCurrentMap());
        draco.step(1.05, dummyPlayer, engine.getCurrentMap());
        assertTrue(draco.isVulnerable(), "Draco harus vulnerable setelah Swoop");
        assertEquals(new Position(7, 8), draco.getPosition(), "Swoop harus menggerakkan Draco ke posisi target");

        // 4. Tidak memilih serangan yang sama berturut-turut (lastAttack == Swoop)
        for (int i = 0; i < 15; i++) {
            AttackPattern next = draco.selectAttack(dummyPlayer, engine.getCurrentMap());
            assertFalse(next instanceof Swoop, "Serangan yang sama tidak boleh dipilih 2x berturut-turut");
        }

        // 5. Fase 2 saat health <= 4: WingGust meluas ke radius 2, FireBreath/Swoop durasi 0.5s
        draco.takeDamage(4);
        assertEquals(BossPhase.PHASE_TWO, draco.getPhase());
        assertEquals(0.5, new FireBreath().getDuration(BossPhase.PHASE_TWO));
        assertEquals(0.5, swoop.getDuration(BossPhase.PHASE_TWO));
        Draco centerDraco = new Draco(new Position(7, 10));
        centerDraco.startWarning(new FireBreath(), dummyPlayer, engine.getCurrentMap());
        centerDraco.step(1.05, dummyPlayer, engine.getCurrentMap());
        centerDraco.step(1.05, dummyPlayer, engine.getCurrentMap());
        centerDraco.takeDamage(4);
        Set<Position> wgPhase2 = wingGust.computeTargetTiles(centerDraco, Direction.LEFT, dummyPlayer.getPosition(), engine.getCurrentMap());
        assertTrue(wgPhase2.size() > wgPhase1.size(), "WingGust Fase 2 harus memiliki area lebih luas dari Fase 1");
    }

    @Test
    @DisplayName("F05.2: ChaseEnemy berpatroli saat Player jauh dan mengejar saat jarak <= 3 tile")
    void testChaseEnemyPatrolAndChase() throws Exception {
        GameEngine engine = new GameEngine(MAP_PATH, false);
        engine.initializeGame();

        List<Position> route = List.of(new Position(8, 10), new Position(8, 11), new Position(8, 12), new Position(8, 11));
        ChaseEnemy chase = new ChaseEnemy(new Position(8, 10), 1, 2.0, route);
        Player farPlayer = new Player(new Position(1, 1));

        chase.update(farPlayer, engine.getCurrentMap());
        assertEquals(EnemyState.PATROL, chase.getState());
        assertEquals(new Position(8, 11), chase.getPosition(), "ChaseEnemy harus bergerak mengikuti patrolPath saat PATROL");

        Player nearPlayer = new Player(new Position(8, 9));
        chase.update(nearPlayer, engine.getCurrentMap());
        assertEquals(EnemyState.CHASE, chase.getState());
        assertEquals(new Position(8, 10), chase.getPosition(), "ChaseEnemy harus mengejar Player saat jarak <= 3 tile");
    }
}
