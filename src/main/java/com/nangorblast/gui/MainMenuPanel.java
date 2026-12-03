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

public class MainMenuPanel extends JPanel {

    public static final int PANEL_WIDTH = 728;
    public static final int PANEL_HEIGHT = 628;

    private static final Color WOOD_DARK = new Color(56, 33, 21);
    private static final Color WOOD_MID = new Color(92, 56, 34);
    private static final Color WOOD_LIGHT = new Color(142, 94, 56);
    private static final Color PANEL_INNER = new Color(20, 38, 28, 236);

    private static final Color GOLD_MAIN = new Color(255, 212, 74);
    private static final Color GOLD_SHADOW = new Color(115, 58, 12);
    private static final Color GOLD_HIGHLIGHT = new Color(255, 245, 178);

    private static final Color BTN_IDLE_BG = new Color(28, 54, 40);
    private static final Color BTN_IDLE_BORDER = new Color(84, 134, 98);
    private static final Color BTN_ACTIVE_BG = new Color(56, 118, 72);
    private static final Color BTN_EXIT_ACTIVE_BG = new Color(144, 52, 52);
    private static final Color TEXT_CREAM = new Color(242, 246, 232);
    private static final Color TEXT_MINT = new Color(166, 224, 176);

    private final SpriteAssets assets;
    private final String[] optionLabels = {"START GAME", "HOW TO PLAY", "EXIT"};
    private final Runnable[] optionActions;
    private final Rectangle[] buttonBounds = new Rectangle[3];

    private int selectedIndex = 0;
    private int animTick = 0;
    private final Timer animationTimer;

    public MainMenuPanel(SpriteAssets assets, Runnable onStart, Runnable onHowToPlay, Runnable onExit) {
        this.assets = assets;
        this.optionActions = new Runnable[]{
                onStart != null ? onStart : () -> {},
                onHowToPlay != null ? onHowToPlay : () -> {},
                onExit != null ? onExit : () -> {}
        };

        FontManager.init();
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setFocusable(true);
        setOpaque(true);
        computeButtonLayout(PANEL_WIDTH, PANEL_HEIGHT);

        setupMouseSupport();
        setupKeyboardBindings();

        // Animasi ringan (~12 FPS) untuk sumbu bom menyala, slime memantul, dan idle karakter
        this.animationTimer = new Timer(80, e -> {
            animTick++;
            repaint();
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        startAnimation();
    }

    @Override
    public void removeNotify() {
        stopAnimation();
        super.removeNotify();
    }

    public void startAnimation() {
        if (!animationTimer.isRunning()) {
            animationTimer.start();
        }
    }

    public void stopAnimation() {
        if (animationTimer.isRunning()) {
            animationTimer.stop();
        }
    }

    public void tickAnimation(int tick) {
        this.animTick = tick;
        repaint();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        int wrapped = Math.floorMod(index, optionLabels.length);
        if (this.selectedIndex != wrapped) {
            this.selectedIndex = wrapped;
            repaint();
        }
    }

    public void moveSelection(int delta) {
        setSelectedIndex(selectedIndex + delta);
    }

    public void confirmSelection() {
        optionActions[selectedIndex].run();
    }

    public void selectAndConfirm(int index) {
        setSelectedIndex(index);
        confirmSelection();
    }

    private void computeButtonLayout(int w, int h) {
        int btnW = 312;
        int btnH = 52;
        int startX = (w - btnW) / 2;
        int startY = 266;
        int gap = 16;
        for (int i = 0; i < optionLabels.length; i++) {
            buttonBounds[i] = new Rectangle(startX, startY + i * (btnH + gap), btnW, btnH);
        }
    }

    private void setupMouseSupport() {
        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int hit = findButtonAt(e.getX(), e.getY());
                if (hit >= 0) {
                    setSelectedIndex(hit);
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                } else {
                    setCursor(Cursor.getDefaultCursor());
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                int hit = findButtonAt(e.getX(), e.getY());
                if (hit >= 0) {
                    selectAndConfirm(hit);
                }
            }
        };
        addMouseMotionListener(mouseAdapter);
        addMouseListener(mouseAdapter);
    }

    private int findButtonAt(int x, int y) {
        for (int i = 0; i < buttonBounds.length; i++) {
            if (buttonBounds[i] != null && buttonBounds[i].contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private void setupKeyboardBindings() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "MENU_UP_ARR", () -> {
            if (isShowing()) moveSelection(-1);
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_W, 0), "MENU_UP_W", () -> {
            if (isShowing()) moveSelection(-1);
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "MENU_DOWN_ARR", () -> {
            if (isShowing()) moveSelection(1);
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_S, 0), "MENU_DOWN_S", () -> {
            if (isShowing()) moveSelection(1);
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "MENU_ENTER", () -> {
            if (isShowing()) confirmSelection();
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "MENU_SPACE", () -> {
            if (isShowing()) confirmSelection();
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_1, 0), "MENU_1", () -> {
            if (isShowing()) selectAndConfirm(0);
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_2, 0), "MENU_2", () -> {
            if (isShowing()) selectAndConfirm(1);
        });
        bind(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_3, 0), "MENU_3", () -> {
            if (isShowing()) selectAndConfirm(2);
        });
    }

    private static void bind(InputMap im, ActionMap am, KeyStroke ks, String key, Runnable action) {
        im.put(ks, key);
        am.put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        computeButtonLayout(w, h);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            drawGreenGardenBackdrop(g2, w, h);
            drawTitleHeader(g2, w);
            drawMenuDialogBox(g2, w);
            drawAnimatedGardenCast(g2, w, h);
            drawFooterHint(g2, w, h);
        } finally {
            g2.dispose();
        }
    }

    private void drawGreenGardenBackdrop(Graphics2D g2, int w, int h) {
        int tile = 32;
        // Lantai taman hijau bertekstur Grass.png
        for (int y = 0; y < h; y += tile) {
            for (int x = 0; x < w; x += tile) {
                if (assets != null && assets.grassTile != null) {
                    SpriteAssets.drawPixelArt(g2, assets.grassTile, x, y, tile, tile);
                } else {
                    g2.setColor(((x / tile + y / tile) % 2 == 0) ? new Color(110, 152, 68) : new Color(96, 138, 58));
                    g2.fillRect(x, y, tile, tile);
                }
                if (((x / tile) + (y / tile)) % 2 == 0) {
                    g2.setColor(new Color(18, 54, 24, 26));
                    g2.fillRect(x, y, tile, tile);
                }
            }
        }

        // Gradasi teduh hutan agar judul & panel kayu menonjol
        g2.setPaint(new GradientPaint(0, 0, new Color(8, 26, 16, 175), 0, h, new Color(8, 22, 14, 155)));
        g2.fillRect(0, 0, w, h);

        // Dinding bata hijau dungeon di pinggir atas & bawah
        for (int x = 0; x < w; x += tile) {
            drawWallTile(g2, x, 0, tile, true);
            drawWallTile(g2, x, h - tile, tile, false);
        }

        // Dekorasi pohon Tree.png & semak Bush.png di sisi kiri dan kanan
        if (assets != null && assets.treeTile != null) {
            SpriteAssets.drawPixelArt(g2, assets.treeTile, 16, 48, 96, 108);
            SpriteAssets.drawPixelArt(g2, assets.treeTile, w - 112, 48, 96, 108);
            SpriteAssets.drawPixelArt(g2, assets.treeTile, 8, 252, 84, 95);
            SpriteAssets.drawPixelArt(g2, assets.treeTile, w - 92, 252, 84, 95);
        }
        if (assets != null && assets.destructibleBush != null) {
            SpriteAssets.drawPixelArt(g2, assets.destructibleBush, 26, 176, 44, 38);
            SpriteAssets.drawPixelArt(g2, assets.destructibleBush, w - 70, 176, 44, 38);
            SpriteAssets.drawPixelArt(g2, assets.destructibleBush, 46, 368, 42, 36);
            SpriteAssets.drawPixelArt(g2, assets.destructibleBush, w - 88, 368, 42, 36);
        }
        if (assets != null && assets.destructibleBox != null) {
            SpriteAssets.drawPixelArt(g2, assets.destructibleBox, 18, 426, 42, 40);
            SpriteAssets.drawPixelArt(g2, assets.reinforcedStone, w - 60, 426, 42, 42);
        }
    }

    private void drawWallTile(Graphics2D g2, int x, int y, int size, boolean withCap) {
        if (assets != null && assets.wallBrickTile != null) {
            SpriteAssets.drawPixelArt(g2, assets.wallBrickTile, x, y, size, size);
            if (withCap && assets.wallTopTile != null) {
                SpriteAssets.drawPixelArt(g2, assets.wallTopTile, x, y, size, size);
            }
        } else {
            g2.setColor(new Color(42, 88, 56));
            g2.fillRect(x, y, size, size);
            g2.setColor(new Color(22, 48, 30));
            g2.drawRect(x, y, size - 1, size - 1);
        }
    }

    private void drawTitleHeader(Graphics2D g2, int w) {
        int bannerW = 540;
        int bannerH = 128;
        int bx = (w - bannerW) / 2;
        int by = 54;

        drawRetroFrame(g2, bx, by, bannerW, bannerH, new Color(18, 36, 26, 232), WOOD_LIGHT, WOOD_DARK);

        // Badge versi / mata kuliah
        Font badgeFont = FontManager.getUiFont(11f);
        g2.setFont(badgeFont);
        String badge = "IF2010 OOP 2026  •  16-BIT ARCADE";
        drawCenteredString(g2, badge, w, by + 26, TEXT_MINT);

        // Judul utama "NANGOR BLAST" dengan efek bayangan pixel 3D
        Font titleFont = FontManager.getTitleFont(32f);
        g2.setFont(titleFont);
        String title = "NANGOR BLAST";
        FontMetrics tfm = g2.getFontMetrics();
        int tx = (w - tfm.stringWidth(title)) / 2;
        int ty = by + 78;

        g2.setColor(new Color(24, 14, 8));
        g2.drawString(title, tx + 4, ty + 4);
        g2.setColor(GOLD_SHADOW);
        g2.drawString(title, tx + 2, ty + 2);
        g2.setColor(GOLD_MAIN);
        g2.drawString(title, tx, ty);

        // Subjudul "MAP TYPE A: GREEN GARDEN" dalam pita hijau zamrud
        int pillW = 356;
        int pillH = 26;
        int px = (w - pillW) / 2;
        int py = by + 92;
        g2.setColor(new Color(32, 84, 52));
        g2.fillRect(px, py, pillW, pillH);
        g2.setColor(new Color(108, 198, 128));
        g2.drawRect(px, py, pillW - 1, pillH - 1);

        g2.setFont(FontManager.getButtonFont(12f));
        drawCenteredString(g2, "MAP TYPE A: GREEN GARDEN", w, py + 18, GOLD_HIGHLIGHT);
    }

    private void drawMenuDialogBox(Graphics2D g2, int w) {
        int boxW = 420;
        int boxH = 250;
        int bx = (w - boxW) / 2;
        int by = 224;

        drawRetroFrame(g2, bx, by, boxW, boxH, PANEL_INNER, WOOD_LIGHT, WOOD_DARK);

        g2.setFont(FontManager.getUiFont(11f));
        drawCenteredString(g2, "— PILIH MENU —", w, by + 26, GOLD_MAIN);

        for (int i = 0; i < optionLabels.length; i++) {
            drawMenuButton(g2, buttonBounds[i], i, optionLabels[i], i == selectedIndex);
        }
    }

    private void drawMenuButton(Graphics2D g2, Rectangle rect, int index, String label, boolean active) {
        int x = rect.x;
        int y = rect.y;
        int w = rect.width;
        int h = rect.height;

        Color fill = active
                ? (index == 2 ? BTN_EXIT_ACTIVE_BG : BTN_ACTIVE_BG)
                : BTN_IDLE_BG;
        Color border = active ? GOLD_MAIN : BTN_IDLE_BORDER;

        // Bayangan tombol pixel
        g2.setColor(new Color(8, 16, 12, 180));
        g2.fillRect(x + 4, y + 4, w, h);

        // Badan tombol
        g2.setColor(fill);
        g2.fillRect(x, y, w, h);

        // Highlight bevel atas
        g2.setColor(active ? new Color(255, 240, 170, 95) : new Color(255, 255, 255, 28));
        g2.fillRect(x + 3, y + 3, w - 6, 4);

        // Bingkai pixel 2 lapis
        g2.setColor(WOOD_DARK);
        g2.drawRect(x - 1, y - 1, w + 1, h + 1);
        g2.setColor(border);
        g2.drawRect(x, y, w - 1, h - 1);
        if (active) {
            g2.drawRect(x + 1, y + 1, w - 3, h - 3);
        }

        // Kursor bom menyala berkedip di sisi kiri tombol aktif
        if (active) {
            int pulse = (animTick % 4 < 2) ? 0 : -2;
            drawBombCursor(g2, x + 14, y + 8 + pulse, 34, 34);
            // Indikator panah kanan berkedip halus
            g2.setFont(FontManager.getButtonFont(16f));
            g2.setColor(GOLD_MAIN);
            g2.drawString("<", x + w - 26 + (animTick % 4 < 2 ? 0 : 2), y + 33);
        } else if (assets != null && assets.bombIdle != null) {
            SpriteAssets.drawCenteredPixelArt(g2, assets.bombIdle, x + 18, y + 13, 24, 24, 0.85);
        }

        // Teks tombol tajam (Silkscreen Bold)
        Font btnFont = FontManager.getButtonFont(active ? 17f : 15f);
        g2.setFont(btnFont);
        FontMetrics fm = g2.getFontMetrics();
        int textX = x + (w - fm.stringWidth(label)) / 2 + 8;
        int textY = y + (h + fm.getAscent() - fm.getDescent()) / 2;

        g2.setColor(new Color(10, 16, 12));
        g2.drawString(label, textX + 2, textY + 2);
        g2.setColor(active ? GOLD_HIGHLIGHT : TEXT_CREAM);
        g2.drawString(label, textX, textY);
    }

    private void drawBombCursor(Graphics2D g2, int x, int y, int w, int h) {
        if (assets != null && assets.bombLighted != null && assets.bombLighted.length > 0
                && assets.bombLighted[0] != null) {
            BufferedImage frame = assets.bombLighted[animTick % assets.bombLighted.length];
            SpriteAssets.drawCenteredPixelArt(g2, frame, x, y, w, h, 1.0);
            return;
        }
        // Fallback grafis sederhana jika aset bomb tidak ditemukan
        g2.setColor(new Color(38, 42, 58));
        g2.fillOval(x + 6, y + 10, w - 12, h - 12);
        g2.setColor((animTick % 2 == 0) ? Color.ORANGE : Color.YELLOW);
        g2.fillOval(x + w / 2 - 4, y + 2, 8, 8);
    }

    private void drawAnimatedGardenCast(Graphics2D g2, int w, int h) {
        int stageY = 486;
        int stageW = 540;
        int stageX = (w - stageW) / 2;

        // Panggung rumput kecil tempat Deeper, Slime, Mushroom, & Boss Draco beranimasi
        drawRetroFrame(g2, stageX, stageY, stageW, 74, new Color(24, 52, 34, 215), new Color(96, 164, 108), WOOD_DARK);

        int bobA = (int) Math.round(Math.sin(animTick * 0.55) * 3.0);
        int bobB = (int) Math.round(Math.sin(animTick * 0.55 + 1.5) * 3.0);

        BufferedImage deeper = (assets != null && assets.charIdleDownFrames != null && assets.charIdleDownFrames[0] != null)
                ? assets.charIdleDownFrames[animTick % assets.charIdleDownFrames.length]
                : (assets != null ? assets.getPlayerSprite(Direction.DOWN, animTick, false) : null);
        BufferedImage bomb = (assets != null && assets.bombLighted != null)
                ? assets.bombLighted[animTick % assets.bombLighted.length] : null;
        BufferedImage slime = (assets != null && assets.slimeGreenFrames != null && assets.slimeGreenFrames[0] != null)
                ? assets.slimeGreenFrames[animTick % assets.slimeGreenFrames.length] : null;
        BufferedImage mushroom = (assets != null) ? assets.getPatrolSprite(Direction.DOWN, animTick) : null;
        BufferedImage draco = (assets != null && assets.dracoPhase1Idle != null)
                ? assets.dracoPhase1Idle[animTick % assets.dracoPhase1Idle.length] : null;

        BufferedImage[] cast = {deeper, bomb, slime, mushroom, draco};
        String[] names = {"DEEPER", "BOMB", "SLIME", "PATROL", "DRACO"};

        int slotW = stageW / cast.length;
        g2.setFont(FontManager.getUiFont(10f));
        for (int i = 0; i < cast.length; i++) {
            int cx = stageX + i * slotW;
            int dy = (i % 2 == 0) ? bobA : bobB;
            if (cast[i] != null) {
                SpriteAssets.drawCenteredPixelArt(g2, cast[i], cx + 22, stageY + 6 + dy, slotW - 44, 42, 0.96);
            } else {
                g2.setColor(i == 4 ? new Color(220, 72, 62) : new Color(90, 200, 120));
                g2.fillRect(cx + slotW / 2 - 12, stageY + 14 + dy, 24, 24);
            }
            Color lblColor = (i == 4) ? new Color(255, 134, 118) : TEXT_CREAM;
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(lblColor);
            g2.drawString(names[i], cx + (slotW - fm.stringWidth(names[i])) / 2, stageY + 64);
        }
    }

    private void drawFooterHint(Graphics2D g2, int w, int h) {
        g2.setFont(FontManager.getBodyFont(19f));
        String hint = "[W/S / PANAH] Pilih   |   [ENTER / SPACE] Konfirmasi   |   [MOUSE] Hover & Klik";
        drawCenteredString(g2, hint, w, h - 42, GOLD_HIGHLIGHT);
    }

    static void drawRetroFrame(Graphics2D g2, int x, int y, int w, int h,
                               Color fill, Color lightBorder, Color darkBorder) {
        // Bayangan luar
        g2.setColor(new Color(6, 14, 10, 175));
        g2.fillRect(x + 5, y + 5, w, h);

        // Isi panel
        g2.setColor(fill);
        g2.fillRect(x, y, w, h);

        // Bingkai kayu/batu retro bertingkat
        g2.setColor(darkBorder);
        g2.drawRect(x - 2, y - 2, w + 3, h + 3);
        g2.setColor(WOOD_MID);
        g2.drawRect(x - 1, y - 1, w + 1, h + 1);
        g2.setColor(lightBorder);
        g2.drawRect(x, y, w - 1, h - 1);
        g2.drawRect(x + 1, y + 1, w - 3, h - 3);

        // Paku emas di 4 sudut bingkai
        g2.setColor(GOLD_MAIN);
        g2.fillRect(x + 4, y + 4, 4, 4);
        g2.fillRect(x + w - 8, y + 4, 4, 4);
        g2.fillRect(x + 4, y + h - 8, 4, 4);
        g2.fillRect(x + w - 8, y + h - 8, 4, 4);
    }

    private static void drawCenteredString(Graphics2D g2, String text, int containerWidth, int y, Color color) {
        FontMetrics fm = g2.getFontMetrics();
        int x = (containerWidth - fm.stringWidth(text)) / 2;
        g2.setColor(new Color(8, 16, 12));
        g2.drawString(text, x + 1, y + 1);
        g2.setColor(color);
        g2.drawString(text, x, y);
    }
}
