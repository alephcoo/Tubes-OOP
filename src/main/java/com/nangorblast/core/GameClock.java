package com.nangorblast.core;

/**
 * GameClock: jam monotonik permainan yang mendukung pause/resume
 * agar seluruh perhitungan delta-time konsisten dan bebas lompatan waktu saat dijeda.
 *
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F09.3, F09.5
 */
public class GameClock {

    private long lastNanoTime;
    private boolean paused;

    public GameClock() {
        this.lastNanoTime = System.nanoTime();
        this.paused = false;
    }

    /**
     * Mengembalikan selang waktu (detik) sejak pemanggilan terakhir.
     * Jika sedang pause, selalu mengembalikan 0.0.
     */
    public synchronized double tickDeltaSeconds() {
        long now = System.nanoTime();
        if (paused) {
            lastNanoTime = now;
            return 0.0;
        }
        double dt = (now - lastNanoTime) / 1_000_000_000.0;
        lastNanoTime = now;
        // Batasi lonjakan delta maksimum 0.25 detik agar simulasi tetap stabil
        return Math.min(0.25, Math.max(0.0, dt));
    }

    public synchronized void pause() {
        this.paused = true;
    }

    public synchronized void resume() {
        this.paused = false;
        this.lastNanoTime = System.nanoTime();
    }

    public synchronized void reset() {
        this.paused = false;
        this.lastNanoTime = System.nanoTime();
    }

    public synchronized boolean isPaused() {
        return paused;
    }
}
