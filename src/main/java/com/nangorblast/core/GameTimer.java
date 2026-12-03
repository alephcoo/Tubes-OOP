package com.nangorblast.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * GameTimer: hitung mundur waktu permainan 300 detik di thread tersendiri,
 * otomatis berhenti sementara ketika permainan berada pada state PAUSED.
 *
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F00.2, F09.3, F09.5
 */
public class GameTimer implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(GameTimer.class);

    public static final int TOTAL_SECONDS = 300;
    private static final long SLICE_MS = 100L;

    private final AtomicInteger secondsRemaining = new AtomicInteger(TOTAL_SECONDS);
    private final Runnable onTimeUp;
    private volatile boolean running = false;
    private volatile boolean paused = false;

    public GameTimer(Runnable onTimeUp) {
        this.onTimeUp = onTimeUp;
    }

    @Override
    public void run() {
        Thread.currentThread().setName("timer-thread");
        log.info("Timer permainan dimulai ({} detik)", secondsRemaining.get());
        running = true;
        long accumulatedActiveMs = 0L;
        long lastCheckMs = System.currentTimeMillis();

        while (running && secondsRemaining.get() > 0) {
            try {
                Thread.sleep(SLICE_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }

            long now = System.currentTimeMillis();
            if (!paused && running) {
                accumulatedActiveMs += Math.max(0L, now - lastCheckMs);
                while (accumulatedActiveMs >= 1000L && secondsRemaining.get() > 0) {
                    accumulatedActiveMs -= 1000L;
                    int left = secondsRemaining.decrementAndGet();
                    log.debug("Sisa waktu permainan: {} detik", left);
                }
            }
            lastCheckMs = now;
        }

        if (running && secondsRemaining.get() <= 0) {
            log.info("Waktu permainan habis (0 detik)");
            if (onTimeUp != null) {
                onTimeUp.run();
            }
        }

        running = false;
        log.info("Timer thread berhenti");
    }

    public void pause() {
        paused = true;
        log.info("Timer di-pause pada sisa {} detik", secondsRemaining.get());
    }

    public void resume() {
        paused = false;
        log.info("Timer dilanjutkan dari {} detik", secondsRemaining.get());
    }

    public void stop() {
        running = false;
    }

    public void reset() {
        secondsRemaining.set(TOTAL_SECONDS);
        paused = false;
    }

    public void setSecondsRemaining(int seconds) {
        secondsRemaining.set(Math.max(0, seconds));
    }

    public int getSecondsRemaining() {
        return secondsRemaining.get();
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isRunning() {
        return running;
    }
}
