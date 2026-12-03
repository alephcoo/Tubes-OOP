package com.nangorblast;

import com.nangorblast.core.GameEngine;
import com.nangorblast.gui.GameWindow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        boolean guiMode = false;
        String mapPath = GameEngine.DEFAULT_MAP_PATH;

        if (args != null) {
            for (String arg : args) {
                if (arg == null || arg.isBlank()) {
                    continue;
                }
                if ("--gui".equalsIgnoreCase(arg) || "-g".equalsIgnoreCase(arg)) {
                    guiMode = true;
                } else {
                    mapPath = arg;
                }
            }
        }

        if (guiMode) {
            final String resolvedMapPath = mapPath;
            log.info("=== Memulai Nangor Blast Mode GUI (map={}) ===", resolvedMapPath);
            SwingUtilities.invokeLater(() -> {
                GameWindow window = new GameWindow(resolvedMapPath);
                window.setVisible(true);
            });
            return;
        }

        log.info("=== Memulai Nangor Blast Mode CLI (map={}) ===", mapPath);
        GameEngine engine = new GameEngine(mapPath, true);
        engine.start();
    }
}
