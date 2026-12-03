package com.nangorblast.event;

import com.nangorblast.world.Position;

/**
 * Kontrak event permainan untuk komunikasi antar-komponen (Observer Pattern).
 * PIC: Kyan Saktya Diraya (18224105)
 */
public sealed interface GameEvent permits
        GameEvent.EnemyDefeated,
        GameEvent.BossDefeated,
        GameEvent.PlayerLostLife,
        GameEvent.BlockDestroyed,
        GameEvent.PowerUpCollected {

    record EnemyDefeated(int scoreValue) implements GameEvent {}

    record BossDefeated(int scoreValue) implements GameEvent {}

    record PlayerLostLife(int livesLeft) implements GameEvent {}

    record BlockDestroyed(Position position) implements GameEvent {}

    record PowerUpCollected(String powerUpName) implements GameEvent {}
}
