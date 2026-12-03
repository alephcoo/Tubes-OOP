package com.nangorblast.core;

/**
 * GameState: representasi kondisi permainan beserta aturan transisinya (State Pattern).
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F09.2
 */
public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    WIN,
    LOSE;

    /**
     * Memeriksa apakah transisi dari state saat ini menuju state berikutnya valid.
     */
    public boolean canTransitionTo(GameState next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case MENU -> next == PLAYING;
            case PLAYING -> next == PAUSED || next == WIN || next == LOSE || next == MENU || next == PLAYING;
            case PAUSED -> next == PLAYING || next == MENU;
            case WIN, LOSE -> next == MENU || next == PLAYING;
        };
    }
}
