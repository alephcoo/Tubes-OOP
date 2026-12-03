package com.nangorblast.gui;

import com.nangorblast.entity.Entity;
import com.nangorblast.entity.bomb.BombType;
import com.nangorblast.entity.enemy.Draco;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.render.GameStateSnapshot;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class HudPanel extends JPanel {

    private static final Color BG_TOP = new Color(18, 34, 28);
    private static final Color BG_BOTTOM = new Color(12, 23, 19);
    private static final Color CARD_BG = new Color(26, 46, 38);
    private static final Color CARD_BORDER = new Color(64, 114, 90);
    private static final Color ACCENT_GOLD = new Color(246, 200, 95);
    private static final Color ACCENT_CYAN = new Color(86, 214, 235);
    private static final Color TEXT_LIGHT = new Color(235, 244, 238);
    private static final Color TEXT_DIM = new Color(145, 173, 158);

    private final SpriteAssets assets;
    private GameStateSnapshot snapshot;
    private int animFrame;

    public HudPanel(SpriteAssets assets) {
        this.assets = assets;
        setPreferredSize(new Dimension(728, 72));
        setOpaque(true);
    }

    public void updateState(GameStateSnapshot snapshot, int animFrame) {
        this.snapshot = snapshot;
        this.animFrame = animFrame;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOTTOM));
            g2.fillRect(0, 0, w, h);

            g2.setColor(new Color(48, 86, 68));
            g2.fillRect(0, h - 2, w, 2);

            if (snapshot == null) {
                return;
            }

            // 1. Card Nyawa (kiri)
            drawCard(g2, 12, 10, 146, 52);
            drawLabel(g2, "LIVES", 22, 25, TEXT_DIM, 10);
            int lives = Math.max(0, snapshot.lives());
            for (int i = 0; i < Math.min(5, Math.max(3, lives)); i++) {
                int hx = 22 + i * 24;
                if (i < lives) {
                    SpriteAssets.drawPixelArt(g2, assets.heartIcon, hx, 32, 20, 20);
                } else {
                    g2.setColor(new Color(45, 62, 54));
                    g2.fillOval(hx + 2, 34, 16, 16);
                }
            }

            // 2. Card Skor & Timer (tengah-kiri)
            drawCard(g2, 166, 10, 186, 52);
            drawLabel(g2, "SCORE", 178, 25, TEXT_DIM, 10);
            drawValue(g2, String.format("%05d", snapshot.score()), 178, 49, ACCENT_GOLD, 18);

            int clamped = Math.max(0, snapshot.timeLeft());
            String timeStr = String.format("%02d:%02d", clamped / 60, clamped % 60);
            Color timeColor = (clamped <= 20) ? new Color(255, 107, 107)
                    : (clamped <= 60 ? new Color(255, 198, 92) : TEXT_LIGHT);
            drawLabel(g2, "TIME", 274, 25, TEXT_DIM, 10);
            drawValue(g2, timeStr, 274, 49, timeColor, 18);

            // 3. Card Slot Bomb [1][2][3]
            drawCard(g2, 360, 10, 206, 52);
            drawBombSlot(g2, 368, 16, 58, 40, "1", BombType.NORMAL, true);
            drawBombSlot(g2, 433, 16, 58, 40, "2", BombType.PUMPED, true);
            drawBombSlot(g2, 498, 16, 60, 40, "3", BombType.REMOTE, snapshot.remoteUnlocked());

            // 4. Card Status Enemy / Boss Draco (kanan)
            int rightCardX = 574;
            int rightCardW = Math.max(142, w - rightCardX - 12);
            drawCard(g2, rightCardX, 10, rightCardW, 52);
            drawEnemyStatus(g2, rightCardX + 10, 16, rightCardW - 20);
        } finally {
            g2.dispose();
        }
    }

    private void drawBombSlot(Graphics2D g2, int x, int y, int w, int h,
                              String key, BombType type, boolean unlocked) {
        boolean selected = snapshot.activeBomb() == type;
        g2.setColor(selected ? new Color(46, 94, 72) : new Color(18, 33, 27));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        g2.setStroke(new BasicStroke(selected ? 2f : 1f));
        g2.setColor(selected ? ACCENT_GOLD : (unlocked ? new Color(62, 95, 80) : new Color(55, 55, 62)));
        g2.drawRoundRect(x, y, w, h, 8, 8);

        g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 10));
        g2.setColor(selected ? ACCENT_GOLD : TEXT_DIM);
        g2.drawString("[" + key + "]", x + 4, y + 12);

        BufferedImage icon;
        String shortName;
        if (type == BombType.NORMAL) {
            icon = assets.bombIdle;
            shortName = "NRM";
        } else if (type == BombType.PUMPED) {
            icon = assets.bombLighted[(animFrame / 4) % assets.bombLighted.length];
            shortName = "PMP";
        } else {
            icon = unlocked ? assets.remoteSwitchBlue : assets.bombOutline;
            shortName = unlocked ? "RMT" : "LCK";
        }

        SpriteAssets.drawCenteredPixelArt(g2, icon, x + w - 28, y + 4, 24, 24, 0.92);

        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g2.setColor(unlocked ? (selected ? TEXT_LIGHT : TEXT_DIM) : new Color(140, 105, 105));
        g2.drawString(shortName, x + 5, y + h - 6);
    }

    private void drawEnemyStatus(Graphics2D g2, int x, int y, int w) {
        int normalAlive = 0;
        Draco draco = null;
        for (Entity e : snapshot.entities()) {
            if (e instanceof Draco d) {
                draco = d;
            } else if (e instanceof Enemy enemy && enemy.isAlive()) {
                normalAlive++;
            }
        }

        boolean bossAlive = draco != null && draco.isAlive();
        if (bossAlive) {
            String tag = draco.isVulnerable() ? "DRACO (VULN!)" : "BOSS DRACO";
            drawLabel(g2, tag, x, y + 9,
                    draco.isVulnerable() ? ACCENT_CYAN : new Color(255, 130, 115), 10);

            int barY = y + 16;
            int barH = 12;
            g2.setColor(new Color(45, 22, 24));
            g2.fillRoundRect(x, barY, w, barH, 6, 6);

            double ratio = Math.max(0.0, Math.min(1.0, (double) draco.getHealth() / Math.max(1, draco.getMaxHealth())));
            g2.setColor(draco.isVulnerable() ? ACCENT_CYAN : new Color(228, 76, 60));
            g2.fillRoundRect(x, barY, (int) Math.round(w * ratio), barH, 6, 6);
            g2.setColor(new Color(255, 210, 190, 150));
            g2.drawRoundRect(x, barY, w, barH, 6, 6);

            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            g2.setColor(TEXT_DIM);
            g2.drawString("HP " + draco.getHealth() + "/" + draco.getMaxHealth() + " | Mob: " + normalAlive,
                    x, y + 40);
        } else if (normalAlive > 0) {
            drawLabel(g2, "ENEMIES LEFT", x, y + 10, TEXT_DIM, 10);
            drawValue(g2, normalAlive + " Mob", x, y + 34, ACCENT_GOLD, 16);
        } else {
            drawLabel(g2, "EXIT OPEN!", x, y + 10, new Color(110, 240, 150), 11);
            drawValue(g2, "Go to Stairs", x, y + 34, TEXT_LIGHT, 13);
        }
    }

    private void drawCard(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(CARD_BG);
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(CARD_BORDER);
        g2.drawRoundRect(x, y, w, h, 10, 10);
    }

    private void drawLabel(Graphics2D g2, String text, int x, int y, Color color, int size) {
        g2.setFont(FontManager.getUiFont((float) size));
        g2.setColor(color);
        g2.drawString(text, x, y);
    }

    private void drawValue(Graphics2D g2, String text, int x, int y, Color color, int size) {
        g2.setFont(FontManager.getButtonFont((float) size));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(text, x, y);
        fm.stringWidth(text);
    }
}
