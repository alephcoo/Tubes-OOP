package com.nangorblast.exception;

/**
 * Exception yang dilempar ketika input pilihan menu tidak valid.
 * PIC: Kyan Saktya Diraya (18224105)
 * Fitur: F09.1.2
 */
public class InvalidMenuInputException extends Exception {
    public InvalidMenuInputException(String message) {
        super(message);
    }
}
