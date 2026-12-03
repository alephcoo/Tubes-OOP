package com.nangorblast.score;

import com.nangorblast.event.GameEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * ScoreManager: mengelola perhitungan skor pemain secara thread-safe.
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F08
 */
public class ScoreManager {

    private static final Logger log = LoggerFactory.getLogger(ScoreManager.class);

    public static final int SCORE_NORMAL_ENEMY = 100;
    public static final int SCORE_BOSS = 500;
    public static final int BONUS_PER_LIFE = 100;
    public static final int BONUS_PER_SECOND = 10;

    private final AtomicInteger score = new AtomicInteger(0);
    private volatile boolean winBonusApplied = false;

    public void addNormalEnemyKill() {
        int updated = score.addAndGet(SCORE_NORMAL_ENEMY);
        log.info("Normal enemy dikalahkan (+{}) -> skor={}", SCORE_NORMAL_ENEMY, updated);
    }

    public void addBossKill() {
        int updated = score.addAndGet(SCORE_BOSS);
        log.info("Boss Draco dikalahkan (+{}) -> skor={}", SCORE_BOSS, updated);
    }

    /**
     * Listener untuk EventBus (Observer Pattern).
     */
    public void onGameEvent(GameEvent event) {
        if (event instanceof GameEvent.EnemyDefeated e) {
            int updated = score.addAndGet(Math.max(0, e.scoreValue()));
            log.info("Event EnemyDefeated (+{}) -> skor={}", e.scoreValue(), updated);
        } else if (event instanceof GameEvent.BossDefeated b) {
            int updated = score.addAndGet(Math.max(0, b.scoreValue()));
            log.info("Event BossDefeated (+{}) -> skor={}", b.scoreValue(), updated);
        }
    }

    /**
     * Menambahkan bonus nyawa tersisa dan sisa waktu hanya saat kondisi WIN (F08.1.5).
     */
    public synchronized void applyWinBonus(int livesRemaining, int secondsRemaining) {
        if (winBonusApplied) {
            return;
        }
        int safeLives = Math.max(0, livesRemaining);
        int safeSeconds = Math.max(0, secondsRemaining);
        int lifeBonus = safeLives * BONUS_PER_LIFE;
        int timeBonus = safeSeconds * BONUS_PER_SECOND;
        int updated = score.addAndGet(lifeBonus + timeBonus);
        winBonusApplied = true;
        log.info("Win bonus diterapkan: lives={} (+{}), time={}s (+{}) -> skor akhir={}",
                safeLives, lifeBonus, safeSeconds, timeBonus, updated);
    }

    public synchronized void reset() {
        score.set(0);
        winBonusApplied = false;
        log.info("Skor di-reset ke 0");
    }

    public int getScore() {
        return score.get();
    }
}
