package com.nangorblast.input;

/**
 * Representasi perintah input pemain (Command Pattern).
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F09.1, F09.3, F09.5
 */
public enum Command {
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,
    PLACE_BOMB,
    DETONATE_REMOTE,
    SELECT_NORMAL_BOMB,
    SELECT_PUMPED_BOMB,
    SELECT_REMOTE_BOMB,
    KEY_E,
    KEY_R,
    KEY_Q,
    PAUSE,
    RESUME,
    RESTART,
    CONFIRM,
    QUIT,
    INVALID,
    NONE
}
