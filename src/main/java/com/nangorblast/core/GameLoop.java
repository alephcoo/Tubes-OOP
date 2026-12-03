package com.nangorblast.core;

import com.nangorblast.input.Command;
import com.nangorblast.render.GameStateSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.locks.LockSupport;

/**
 * GameLoop: loop utama permainan yang berjalan pada thread tersendiri dengan tick tetap 50 ms (20 TPS).
 * Mengambil command pemain, memperbarui Player, Bomb, Explosion, Power-Up, mengecek WIN/LOSE,
 * dan memicu rendering di luar lock dunia.
 *
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F09.3, F09.4, F09.5
 */
public class GameLoop implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(GameLoop.class);

    public static final long TICK_MS = 50L;
    private static final long PERIODIC_RENDER_MS = 150L;

    private final GameEngine engine;
    private final GameClock loopClock = new GameClock();

    private volatile boolean running = false;
    private volatile boolean paused = false;
    private long lastRenderMs = 0L;

    public GameLoop(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void run() {
        Thread.currentThread().setName("game-loop-thread");
        log.info("Game loop dimulai (tick={} ms)", TICK_MS);
        running = true;
        loopClock.reset();

        // Render awal saat permainan dimulai
        renderFrameIfNeeded(true);

        while (running) {
            long tickStart = System.currentTimeMillis();

            // 1. Proses input pemain (tetap dibaca saat PAUSED agar bisa Resume / Restart / Quit)
            drainCommands();

            if (!running) {
                break;
            }

            // 2. Update dunia permainan bila sedang PLAYING
            if (!paused && engine.getState() == GameState.PLAYING) {
                double dt = loopClock.tickDeltaSeconds();
                engine.updateWorldTick(dt);

                // 3. Render di luar worldLock agar tidak menahan thread lain
                boolean periodicDue = (System.currentTimeMillis() - lastRenderMs) >= PERIODIC_RENDER_MS;
                renderFrameIfNeeded(periodicDue);
            }

            long elapsed = System.currentTimeMillis() - tickStart;
            long sleepMs = TICK_MS - elapsed;
            if (sleepMs > 0) {
                LockSupport.parkNanos(sleepMs * 1_000_000L);
            }
        }

        running = false;
        log.info("Game loop berhenti");
    }

    private void drainCommands() {
        Command cmd;
        while (running && (cmd = engine.getInputHandler().poll()) != Command.NONE) {
            engine.processCommand(cmd);
        }
    }

    private void renderFrameIfNeeded(boolean force) {
        if (!force && !engine.consumeRenderDirty()) {
            return;
        }
        GameStateSnapshot snapshot = engine.captureSnapshot();
        if (snapshot != null && engine.getRenderer() != null && engine.getState() == GameState.PLAYING) {
            engine.getRenderer().renderGame(snapshot);
            lastRenderMs = System.currentTimeMillis();
        }
    }

    public void pause() {
        paused = true;
        loopClock.pause();
        log.info("Game loop di-pause");
    }

    public void resume() {
        loopClock.resume();
        paused = false;
        engine.markRenderDirty();
        log.info("Game loop dilanjutkan");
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
