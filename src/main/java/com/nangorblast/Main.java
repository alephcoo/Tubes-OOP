package com.nangorblast;

import com.nangorblast.core.GameEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry point permainan CLI Nangor Blast.
 * IF2010 Pemrograman Berorientasi Objek 2026 — Map Type A: Green Garden.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        String mapPath = (args != null && args.length > 0 && !args[0].isBlank())
                ? args[0]
                : GameEngine.DEFAULT_MAP_PATH;

        log.info("=== Memulai Nangor Blast (map={}) ===", mapPath);
        GameEngine engine = new GameEngine(mapPath, true);
        engine.start();
    }
}
