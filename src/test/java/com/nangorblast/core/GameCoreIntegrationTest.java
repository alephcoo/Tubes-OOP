package com.nangorblast.core;

import com.nangorblast.entity.bomb.BombType;
import com.nangorblast.entity.enemy.BossEnemy;
import com.nangorblast.entity.enemy.Draco;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.event.EventBus;
import com.nangorblast.event.GameEvent;
import com.nangorblast.exception.InvalidMenuInputException;
import com.nangorblast.input.Command;
import com.nangorblast.score.ScoreManager;
import com.nangorblast.world.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
                // Picu siklus warning -> attack agar Draco menjadi vulnerable lalu beri damage
                draco.update(engine.getPlayer(), engine.getCurrentMap());
                Thread.sleep(1050);
                draco.update(engine.getPlayer(), engine.getCurrentMap());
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
}
