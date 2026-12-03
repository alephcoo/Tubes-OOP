package com.nangorblast.gui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;

public final class FontManager {

    private static final Logger log = LoggerFactory.getLogger(FontManager.class);

    private static final String PATH_PRESS_START = "/fonts/PressStart2P-Regular.ttf";
    private static final String PATH_SILKSCREEN_REGULAR = "/fonts/Silkscreen-Regular.ttf";
    private static final String PATH_SILKSCREEN_BOLD = "/fonts/Silkscreen-Bold.ttf";
    private static final String PATH_VT323 = "/fonts/VT323-Regular.ttf";

    private static volatile boolean initialized = false;
    private static Font pressStartBase;
    private static Font silkscreenRegularBase;
    private static Font silkscreenBoldBase;
    private static Font vt323Base;

    private FontManager() {
    }

    /**
     * Memuat dan mendaftarkan seluruh font pixel-art ke GraphicsEnvironment sekali saja.
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        pressStartBase = loadAndRegister(PATH_PRESS_START, Font.BOLD);
        silkscreenRegularBase = loadAndRegister(PATH_SILKSCREEN_REGULAR, Font.PLAIN);
        silkscreenBoldBase = loadAndRegister(PATH_SILKSCREEN_BOLD, Font.BOLD);
        vt323Base = loadAndRegister(PATH_VT323, Font.PLAIN);
        initialized = true;
    }

    /**
     * Font judul arcade tebal (Press Start 2P).
     */
    public static Font getTitleFont(float size) {
        init();
        return pressStartBase.deriveFont(size);
    }

    /**
     * Font tombol menu & header kartu yang tajam (Silkscreen Bold).
     */
    public static Font getButtonFont(float size) {
        init();
        return silkscreenBoldBase.deriveFont(size);
    }

    /**
     * Font label UI & badge kecil (Silkscreen Regular).
     */
    public static Font getUiFont(float size) {
        init();
        return silkscreenRegularBase.deriveFont(size);
    }

    /**
     * Font teks panduan & subtitle yang lega dan nyaman dibaca (VT323).
     */
    public static Font getBodyFont(float size) {
        init();
        return vt323Base.deriveFont(size);
    }

    /**
     * Mengembalikan true jika minimal font utama dari resources berhasil dimuat (bukan fallback).
     */
    public static boolean isCustomFontLoaded() {
        init();
        return !Font.MONOSPACED.equalsIgnoreCase(pressStartBase.getFamily());
    }

    private static Font loadAndRegister(String resourcePath, int fallbackStyle) {
        try (InputStream is = FontManager.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                log.warn("Berkas font tidak ditemukan di classpath: {}, memakai fallback MONOSPACED", resourcePath);
                return new Font(Font.MONOSPACED, fallbackStyle, 14);
            }
            Font loaded = Font.createFont(Font.TRUETYPE_FONT, is);
            try {
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(loaded);
            } catch (Exception regEx) {
                log.debug("Registrasi font ke GraphicsEnvironment dilewati: {}", regEx.getMessage());
            }
            log.info("Font pixel-art berhasil dimuat: {} ({})", loaded.getFontName(), resourcePath);
            return loaded;
        } catch (FontFormatException | IOException e) {
            log.error("Gagal memuat font {}: {} — memakai fallback MONOSPACED", resourcePath, e.getMessage());
            return new Font(Font.MONOSPACED, fallbackStyle, 14);
        }
    }
}
