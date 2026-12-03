package com.nangorblast.core;

import com.nangorblast.entity.enemy.BossEnemy;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;

/**
 * EnemyLoop: thread konkuren khusus yang memperbarui pergerakan Normal Enemy
 * serta siklus serangan Boss Draco secara berkala di bawah koordinasi satu world lock.
 *
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F05, F09.3, F09.5
 */
public class EnemyLoop implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(EnemyLoop.class);
    private static final long TICK_MS = 50L;

    private final GameEngine engine;
    private final GameClock enemyClock = new GameClock();
    private final java.util.Map<Enemy, Double> moveAccumulators = new IdentityHashMap<>();

    private volatile boolean running = false;
    private volatile boolean paused = false;

    public EnemyLoop(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void run() {
        Thread.currentThread().setName("enemy-loop-thread");
        log.info("Enemy loop thread dimulai");
        running = true;
        enemyClock.reset();

        while (running) {
            long startMs = System.currentTimeMillis();

            if (!paused) {
                double dt = enemyClock.tickDeltaSeconds();
                stepEnemies(dt);
            }

            long elapsed = System.currentTimeMillis() - startMs;
            long remaining = TICK_MS - elapsed;
            if (remaining > 0) {
                LockSupport.parkNanos(remaining * 1_000_000L);
            }
        }

        log.info("Enemy loop thread berhenti");
    }

    public void stepEnemies(double dt) {
        ReentrantLock lock = engine.getWorldLock();
        lock.lock();
        try {
            if (engine.getState() != GameState.PLAYING) {
                return;
            }
            Map map = engine.getCurrentMap();
            Player player = engine.getPlayer();
            List<Enemy> enemies = engine.getEnemiesInternal();
            if (map == null || player == null || enemies == null) {
                return;
            }

            boolean anyMovedOrUpdated = false;
            for (Enemy enemy : enemies) {
                if (enemy == null || !enemy.isAlive()) {
                    continue;
                }

                if (enemy instanceof BossEnemy) {
                    enemy.update(player, map);
                    anyMovedOrUpdated = true;
                } else {
                    double speed = Math.max(0.5, enemy.getSpeed());
                    double interval = 1.0 / speed;
                    double acc = moveAccumulators.getOrDefault(enemy, 0.0) + dt;
                    if (acc >= interval) {
                        acc -= interval;
                        enemy.update(player, map);
                        anyMovedOrUpdated = true;
                    }
                    moveAccumulators.put(enemy, acc);
                }

                // Cek damage kontak apabila musuh berada pada tile yang sama dengan Player (F01.2.2 & F05)
                if (player.isActive() && enemy.isAlive()
                        && enemy.getPosition() != null
                        && enemy.getPosition().equals(player.getPosition())) {
                    player.takeDamage(1);
                    anyMovedOrUpdated = true;
                }
            }

            if (anyMovedOrUpdated) {
                engine.markRenderDirty();
            }
        } finally {
            lock.unlock();
        }
    }

    public void pause() {
        paused = true;
        enemyClock.pause();
        log.info("Enemy loop di-pause");
    }

    public void resume() {
        enemyClock.resume();
        paused = false;
        log.info("Enemy loop dilanjutkan");
    }

    public void stop() {
        running = false;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return paused;
    }
}
