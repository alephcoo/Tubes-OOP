package com.nangorblast.core;

public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    WIN,
    LOSE;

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
