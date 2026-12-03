package com.nangorblast.gui;

import com.nangorblast.world.Direction;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

public class HowToPlayPanel extends JPanel {

    public static final int PANEL_WIDTH = 728;
    public static final int PANEL_HEIGHT = 628;

    private static final Color WOOD_DARK = new Color(56, 33, 21);
    private static final Color WOOD_LIGHT = new Color(142, 94, 56);
    private static final Color CARD_FILL = new Color(18, 36, 27, 238);
    private static final Color GOLD_MAIN = new Color(255, 212, 74);
    private static final Color GOLD_HIGHLIGHT = new Color(255, 245, 178);
    private static final Color TEXT_CREAM = new Color(238, 244, 232);
    private static final Color TEXT_MINT = new Color(166, 224, 176);

    private final SpriteAssets assets;
    private final Runnable onBack;
    private final Rectangle backButtonBounds = new Rectangle(214, 540, 300, 44);

    private boolean backHovered = false;
    private int animTick = 0;
    private final Timer animationTimer;

    public HowToPlayPanel(SpriteAssets assets, Runnable onBack) {
        this.assets = assets;
        this.onBack = (onBack != null) ? onBack : () -> {};

        FontManager.init();
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setFocusable(true);
        setOpaque(true);

        setupMouseSupport();
        setupKeyboardBindings();

        this.animationTimer = new Timer(100, e -> {
            animTick++;
            repaint();
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!animationTimer.isRunning()) {
            animationTimer.start();
        }
    }

    @Override
    public void removeNotify() {
        if (animationTimer.isRunning()) {
            animationTimer.stop();
        }
        super.removeNotify();
    }

    private void setupMouseSupport() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean hover = backButtonBounds.contains(e.getPoint());
                if (hover != backHovered) {
                    backHovered = hover;
                    setCursor(hover ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (backButtonBounds.contains(e.getPoint())) {
                    onBack.run();
                }
            }
        };
        addMouseMotionListener(adapter);
        addMouseListener(adapter);
    }

    private void setupKeyboardBindings() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "HELP_ESC");
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "HELP_ENTER");
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_Q, 0), "HELP_Q");
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "HELP_BS");
    }

    private void bind(InputMap im, ActionMap am, KeyStroke ks, String key) {
        im.put(ks, key);
        am.put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    onBack.run();
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        backButtonBounds.setBounds((w - 332) / 2, h - 84, 332, 42);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            drawBackdrop(g2, w, h);
            drawHeader(g2, w);

            int padX = 24;
            int gap = 14;
            int cardW = (w - padX * 2 - gap) / 2;
            int topY = 98;
            int topH = 204;
            int botY = topY + topH + gap;
            int botH = 212;

            drawControlsCard(g2, padX, topY, cardW, topH);
            drawBlocksCard(g2, padX + cardW + gap, topY, cardW, topH);
            drawPowerUpsCard(g2, padX, botY, cardW, botH);
            drawMissionBossCard(g2, padX + cardW + gap, botY, cardW, botH);

            drawBackButton(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawBackdrop(Graphics2D g2, int w, int h) {
        int tile = 32;
        for (int y = 0; y < h; y += tile) {
            for (int x = 0; x < w; x += tile) {
                if (assets != null && assets.grassTile != null) {
                    SpriteAssets.drawPixelArt(g2, assets.grassTile, x, y, tile, tile);
                } else {
                    g2.setColor(new Color(40, 74, 46));
                    g2.fillRect(x, y, tile, tile);
                }
            }
        }
        g2.setPaint(new GradientPaint(0, 0, new Color(10, 26, 18, 210), 0, h, new Color(8, 20, 14, 215)));
        g2.fillRect(0, 0, w, h);

        for (int x = 0; x < w; x += tile) {
            if (assets != null && assets.wallBrickTile != null) {
                SpriteAssets.drawPixelArt(g2, assets.wallBrickTile, x, 0, tile, tile);
                if (assets.wallTopTile != null) {
                    SpriteAssets.drawPixelArt(g2, assets.wallTopTile, x, 0, tile, tile);
                }
                SpriteAssets.drawPixelArt(g2, assets.wallBrickTile, x, h - tile, tile, tile);
            }
        }
    }

    private void drawHeader(Graphics2D g2, int w) {
        g2.setFont(FontManager.getTitleFont(20f));
        String title = "HOW TO PLAY";
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(title)) / 2;
        g2.setColor(new Color(20, 12, 8));
        g2.drawString(title, tx + 3, 62);
        g2.setColor(GOLD_MAIN);
        g2.drawString(title, tx, 59);

        g2.setFont(FontManager.getBodyFont(20f));
        String sub = "PANDUAN KONTROL, BLOK GREEN GARDEN, POWER-UP & BOSS DRACO";
        FontMetrics sfm = g2.getFontMetrics();
        g2.setColor(TEXT_MINT);
        g2.drawString(sub, (w - sfm.stringWidth(sub)) / 2, 82);
    }

    private void drawControlsCard(Graphics2D g2, int x, int y, int w, int h) {
        MainMenuPanel.drawRetroFrame(g2, x, y, w, h, CARD_FILL, WOOD_LIGHT, WOOD_DARK);
        drawCardTitle(g2, "KONTROL KEYBOARD", x + 14, y + 26);

        String[][] rows = {
                {"WASD / ARROW", "Gerak 4 arah"},
                {"SPACE / B", "Pasang Bomb"},
                {"1 / 2 / 3", "Normal / Pumped / Remote"},
                {"E / F", "Ledakkan Remote Bomb"},
                {"P", "Pause / Resume"},
                {"R | Q / ESC", "Restart | Pause / Menu"}
        };

        int ry = y + 52;
        for (String[] row : rows) {
            g2.setFont(FontManager.getUiFont(9.5f));
            g2.setColor(GOLD_HIGHLIGHT);
            g2.drawString(row[0], x + 14, ry);

            g2.setFont(FontManager.getBodyFont(17f));
            g2.setColor(TEXT_CREAM);
            g2.drawString(": " + row[1], x + 114, ry);
            ry += 25;
        }
    }

    private void drawBlocksCard(Graphics2D g2, int x, int y, int w, int h) {
        MainMenuPanel.drawRetroFrame(g2, x, y, w, h, CARD_FILL, WOOD_LIGHT, WOOD_DARK);
        drawCardTitle(g2, "BLOK GREEN GARDEN", x + 14, y + 26);

        Object[][] items = {
                {assets != null ? assets.wallBrickTile : null, "# Indestructible", "Dinding batu permanen"},
                {assets != null ? assets.destructibleBox : null, "D Destructible", "Hancur semua bomb (30% drop)"},
                {assets != null ? assets.reinforcedStone : null, "R Reinforced", "HANYA hancur Pumped Bomb!"},
                {assets != null ? assets.exitOpenTile : null, "X Exit Door", "Buka usai semua musuh kalah"}
        };

        int ry = y + 42;
        for (Object[] item : items) {
            drawSpriteRow(g2, (BufferedImage) item[0], (String) item[1], (String) item[2], x + 14, ry);
            ry += 39;
        }
    }

    private void drawPowerUpsCard(Graphics2D g2, int x, int y, int w, int h) {
        MainMenuPanel.drawRetroFrame(g2, x, y, w, h, CARD_FILL, WOOD_LIGHT, WOOD_DARK);
        drawCardTitle(g2, "5 JENIS POWER-UP", x + 14, y + 26);

        Object[][] items = {
                {assets != null ? assets.bombOutline : null, "+ Extra Bomb", "+1 kapasitas bomb (maks 3)"},
                {assets != null ? assets.redOrbIcon : null, "f Blast Range", "+1 jangkauan api (maks 5)"},
                {assets != null ? assets.greenOrbIcon : null, "s Speed Up", "+50% kecepatan (maks +100%)"},
                {assets != null ? assets.remoteSwitchBlue : null, "r Remote Det.", "Buka Remote Bomb (dijamin 1)"},
                {assets != null ? assets.heartIcon : null, "h Extra Life", "+1 nyawa Deeper (maks 5)"}
        };

        int ry = y + 40;
        for (Object[] item : items) {
            drawSpriteRowCompact(g2, (BufferedImage) item[0], (String) item[1], (String) item[2], x + 14, ry);
            ry += 33;
        }
    }

    private void drawMissionBossCard(Graphics2D g2, int x, int y, int w, int h) {
        MainMenuPanel.drawRetroFrame(g2, x, y, w, h, CARD_FILL, WOOD_LIGHT, WOOD_DARK);
        drawCardTitle(g2, "MISI & BOSS DRACO (B)", x + 14, y + 26);

        BufferedImage deeper = (assets != null) ? assets.getPlayerSprite(Direction.DOWN, animTick, false) : null;
        BufferedImage bomb = (assets != null && assets.bombLighted != null)
                ? assets.bombLighted[animTick % assets.bombLighted.length] : null;
        BufferedImage mob = (assets != null && assets.slimeGreenFrames != null)
                ? assets.slimeGreenFrames[animTick % assets.slimeGreenFrames.length] : null;
        BufferedImage draco = (assets != null && assets.dracoPhase1Idle != null)
                ? assets.dracoPhase1Idle[animTick % assets.dracoPhase1Idle.length] : null;

        Object[][] items = {
                {deeper, "Deeper (P)", "3 nyawa, kebal 1.5s pasca respawn"},
                {bomb, "3 Jenis Bomb", "Nrm(1) | Pumped(2, R) | Remote"},
                {mob, "Normal Enemy", "Patrol & Chase (+100 skor/kill)"},
                {draco, "Boss Draco (B)", "Serang saat VULNERABLE (+500)"}
        };

        int ry = y + 42;
        for (Object[] item : items) {
            drawSpriteRow(g2, (BufferedImage) item[0], (String) item[1], (String) item[2], x + 14, ry);
            ry += 40;
        }
    }

    private void drawCardTitle(Graphics2D g2, String title, int x, int y) {
        g2.setFont(FontManager.getButtonFont(13f));
        g2.setColor(GOLD_MAIN);
        g2.drawString(title, x, y);
        g2.setColor(new Color(98, 152, 108, 120));
        g2.fillRect(x, y + 5, 300, 2);
    }

    private void drawSpriteRow(Graphics2D g2, BufferedImage icon, String title, String desc, int x, int y) {
        drawIconSlot(g2, icon, x, y, 28);
        g2.setFont(FontManager.getUiFont(10f));
        g2.setColor(GOLD_HIGHLIGHT);
        g2.drawString(title, x + 36, y + 12);
        g2.setFont(FontManager.getBodyFont(18f));
        g2.setColor(TEXT_CREAM);
        g2.drawString(desc, x + 36, y + 29);
    }

    private void drawSpriteRowCompact(Graphics2D g2, BufferedImage icon, String title, String desc, int x, int y) {
        drawIconSlot(g2, icon, x, y, 24);
        g2.setFont(FontManager.getUiFont(10f));
        g2.setColor(GOLD_HIGHLIGHT);
        g2.drawString(title, x + 32, y + 10);
        g2.setFont(FontManager.getBodyFont(17f));
        g2.setColor(TEXT_CREAM);
        g2.drawString(desc, x + 32, y + 25);
    }

    private void drawIconSlot(Graphics2D g2, BufferedImage icon, int x, int y, int size) {
        g2.setColor(new Color(28, 54, 38));
        g2.fillRect(x, y, size, size);
        g2.setColor(new Color(88, 140, 100));
        g2.drawRect(x, y, size - 1, size - 1);
        if (icon != null) {
            SpriteAssets.drawCenteredPixelArt(g2, icon, x + 2, y + 2, size - 4, size - 4, 1.0);
        } else {
            g2.setColor(GOLD_MAIN);
            g2.fillRect(x + 6, y + 6, size - 12, size - 12);
        }
    }

    private void drawBackButton(Graphics2D g2) {
        int x = backButtonBounds.x;
        int y = backButtonBounds.y;
        int w = backButtonBounds.width;
        int h = backButtonBounds.height;

        g2.setColor(new Color(8, 16, 12, 180));
        g2.fillRect(x + 3, y + 3, w, h);

        g2.setColor(backHovered ? new Color(62, 134, 82) : new Color(36, 86, 56));
        g2.fillRect(x, y, w, h);

        g2.setColor(backHovered ? GOLD_MAIN : new Color(116, 184, 132));
        g2.drawRect(x, y, w - 1, h - 1);
        if (backHovered) {
            g2.drawRect(x + 1, y + 1, w - 3, h - 3);
        }

        g2.setFont(FontManager.getButtonFont(12f));
        String label = "< KEMBALI KE MENU [ESC / ENTER]";
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (w - fm.stringWidth(label)) / 2;
        int ty = y + (h + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(backHovered ? GOLD_HIGHLIGHT : TEXT_CREAM);
        g2.drawString(label, tx, ty);
    }
}
