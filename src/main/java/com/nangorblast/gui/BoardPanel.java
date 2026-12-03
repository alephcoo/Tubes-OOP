package com.nangorblast.gui;

import com.nangorblast.block.Block;
import com.nangorblast.block.DestructibleBlock;
import com.nangorblast.block.IndestructibleBlock;
import com.nangorblast.block.ReinforcedBlock;
import com.nangorblast.core.GameState;
import com.nangorblast.entity.Entity;
import com.nangorblast.entity.bomb.Bomb;
import com.nangorblast.entity.bomb.BombType;
import com.nangorblast.entity.enemy.BossPhase;
import com.nangorblast.entity.enemy.ChaseEnemy;
import com.nangorblast.entity.enemy.Draco;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.enemy.PatrolEnemy;
import com.nangorblast.entity.player.Player;
import com.nangorblast.powerup.PowerUp;
import com.nangorblast.powerup.PowerUpType;
import com.nangorblast.render.GameStateSnapshot;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Grid;
import com.nangorblast.world.Position;

import javax.swing.JPanel;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;

public class BoardPanel extends JPanel {

    public static final int TILE_SIZE = 52;
    public static final int DEFAULT_COLS = 14;
    public static final int DEFAULT_ROWS = 10;

    private final SpriteAssets assets;
    private final Map<Enemy, Position> lastEnemyPositions = new IdentityHashMap<>();
    private final Map<Enemy, Direction> lastEnemyDirections = new IdentityHashMap<>();

    private Position lastPlayerPos;
    private int playerWalkTicks;

    private GameStateSnapshot snapshot;
    private GameState gameState = GameState.MENU;
    private boolean allEnemiesDefeated = false;
    private int animTick = 0;

    public BoardPanel(SpriteAssets assets) {
        this.assets = assets;
        setPreferredSize(new Dimension(DEFAULT_COLS * TILE_SIZE, DEFAULT_ROWS * TILE_SIZE));
        setBackground(new Color(20, 32, 24));
        setDoubleBuffered(true);
    }

    public void updateFrame(GameStateSnapshot snapshot, GameState state, boolean allEnemiesDefeated, int animTick) {
        this.snapshot = snapshot;
        this.gameState = (state != null) ? state : GameState.MENU;
        this.allEnemiesDefeated = allEnemiesDefeated;
        this.animTick = animTick;
        trackMovements(snapshot);
        repaint();
    }

    public void resetTracking() {
        lastEnemyPositions.clear();
        lastEnemyDirections.clear();
        lastPlayerPos = null;
        playerWalkTicks = 0;
    }

    private void trackMovements(GameStateSnapshot snap) {
        if (snap == null) {
            return;
        }
        for (Entity entity : snap.entities()) {
            if (entity instanceof Player p && p.getPosition() != null) {
                if (lastPlayerPos != null && !lastPlayerPos.equals(p.getPosition())) {
                    playerWalkTicks = 8;
                } else if (playerWalkTicks > 0) {
                    playerWalkTicks--;
                }
                lastPlayerPos = p.getPosition();
            } else if (entity instanceof Enemy enemy && enemy.isAlive() && enemy.getPosition() != null) {
                Position prev = lastEnemyPositions.get(enemy);
                Position curr = enemy.getPosition();
                if (prev != null && !prev.equals(curr)) {
                    int dr = curr.row() - prev.row();
                    int dc = curr.col() - prev.col();
                    if (Math.abs(dr) >= Math.abs(dc)) {
                        lastEnemyDirections.put(enemy, dr < 0 ? Direction.UP : Direction.DOWN);
                    } else {
                        lastEnemyDirections.put(enemy, dc < 0 ? Direction.LEFT : Direction.RIGHT);
                    }
                }
                lastEnemyPositions.put(enemy, curr);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (snapshot == null || snapshot.map() == null || snapshot.map().getGrid() == null) {
                g2.setColor(new Color(20, 32, 24));
                g2.fillRect(0, 0, getWidth(), getHeight());
                return;
            }

            Grid<Block> grid = snapshot.map().getGrid();
            int rows = grid.getRows();
            int cols = grid.getCols();

            int boardW = cols * TILE_SIZE;
            int boardH = rows * TILE_SIZE;
            int offsetX = Math.max(0, (getWidth() - boardW) / 2);
            int offsetY = Math.max(0, (getHeight() - boardH) / 2);

            // 1. Lantai rumput Green Garden & blok
            drawFloorAndBlocks(g2, grid, offsetX, offsetY);

            // 2. Exit door (X)
            Position exitPos = snapshot.map().getExitPosition();
            if (exitPos != null) {
                drawExitTile(g2, exitPos, offsetX, offsetY);
            }

            // 3. Warning tiles serangan Boss Draco
            drawWarningTiles(g2, offsetX, offsetY);

            // 4. Power-Ups (mengambang lembut)
            for (Entity entity : snapshot.entities()) {
                if (entity instanceof PowerUp pu && pu.isActive() && pu.getPosition() != null) {
                    drawPowerUp(g2, pu, offsetX, offsetY);
                }
            }

            // 5. Bom aktif
            for (Entity entity : snapshot.entities()) {
                if (entity instanceof Bomb bomb && bomb.isActive() && bomb.getPosition() != null) {
                    drawBomb(g2, bomb, offsetX, offsetY);
                }
            }

            // 6. Ledakan (Explosion)
            drawExplosions(g2, offsetX, offsetY);

            // 7. Musuh & Boss Draco
            for (Entity entity : snapshot.entities()) {
                if (entity instanceof Enemy enemy && enemy.isAlive() && enemy.getPosition() != null) {
                    drawEnemy(g2, enemy, offsetX, offsetY);
                }
            }

            // 8. Player (Deeper)
            for (Entity entity : snapshot.entities()) {
                if (entity instanceof Player player && player.isActive() && player.getPosition() != null) {
                    drawPlayer(g2, player, offsetX, offsetY);
                }
            }

            // 9. Frame tepi arena
            g2.setColor(new Color(45, 78, 58));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(offsetX, offsetY, boardW, boardH);

            // 10. Overlay visual status PAUSED / WIN / LOSE
            if (gameState == GameState.PAUSED || gameState == GameState.WIN || gameState == GameState.LOSE) {
                drawStateOverlay(g2, offsetX, offsetY, boardW, boardH);
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawFloorAndBlocks(Graphics2D g2, Grid<Block> grid, int ox, int oy) {
        int rows = grid.getRows();
        int cols = grid.getCols();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = ox + c * TILE_SIZE;
                int y = oy + r * TILE_SIZE;

                // Lantai dasar rumput
                SpriteAssets.drawPixelArt(g2, assets.grassTile, x, y, TILE_SIZE, TILE_SIZE);
                if ((r + c) % 2 == 0) {
                    g2.setColor(new Color(22, 60, 28, 22));
                    g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                }

                Block block = grid.get(new Position(r, c));
                if (block == null || !block.isActive()) {
                    continue;
                }

                if (block instanceof IndestructibleBlock) {
                    if (assets.wallBrickTile != null) {
                        SpriteAssets.drawPixelArt(g2, assets.wallBrickTile, x, y, TILE_SIZE, TILE_SIZE);
                        if (r == 0 && assets.wallTopTile != null) {
                            // Lapis parapet bata oranye di atas tembok hijau agar batas atas solid tanpa celah rumput
                            SpriteAssets.drawPixelArt(g2, assets.wallTopTile, x, y, TILE_SIZE, TILE_SIZE);
                        }
                    } else {
                        SpriteAssets.drawCenteredPixelArt(g2, assets.rockTile, x, y, TILE_SIZE, TILE_SIZE, 0.94);
                    }
                    g2.setColor(new Color(14, 28, 20, 65));
                    g2.drawRect(x, y, TILE_SIZE - 1, TILE_SIZE - 1);
                } else if (block instanceof DestructibleBlock) {
                    drawGroundShadow(g2, x, y, 0.78);
                    SpriteAssets.drawCenteredPixelArt(g2, assets.destructibleBox, x, y, TILE_SIZE, TILE_SIZE, 0.88);
                } else if (block instanceof ReinforcedBlock) {
                    drawGroundShadow(g2, x, y, 0.82);
                    SpriteAssets.drawCenteredPixelArt(g2, assets.reinforcedStone, x, y, TILE_SIZE, TILE_SIZE, 0.92);
                    // Highlight sudut besi agar jelas hanya hancur oleh Pumped Bomb
                    g2.setColor(new Color(220, 235, 255, 70));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawRoundRect(x + 4, y + 4, TILE_SIZE - 8, TILE_SIZE - 8, 6, 6);
                }
            }
        }
    }

    private void drawExitTile(Graphics2D g2, Position pos, int ox, int oy) {
        int x = ox + pos.col() * TILE_SIZE;
        int y = oy + pos.row() * TILE_SIZE;

        if (allEnemiesDefeated) {
            SpriteAssets.drawPixelArt(g2, assets.exitOpenTile, x, y, TILE_SIZE, TILE_SIZE);
            float pulse = (float) (0.35 + 0.25 * Math.sin(animTick * 0.22));
            g2.setColor(new Color(80, 255, 160, Math.round(pulse * 255)));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(x + 3, y + 3, TILE_SIZE - 6, TILE_SIZE - 6, 8, 8);
        } else {
            SpriteAssets.drawPixelArt(g2, assets.exitLockedTile, x, y, TILE_SIZE, TILE_SIZE);
            g2.setColor(new Color(0, 0, 0, 90));
            g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
            SpriteAssets.drawCenteredPixelArt(g2, assets.goldenKeyIcon, x, y, TILE_SIZE, TILE_SIZE, 0.45);
        }
    }

    private void drawWarningTiles(Graphics2D g2, int ox, int oy) {
        if (snapshot.warningTiles().isEmpty()) {
            return;
        }
        float alpha = (float) (0.28 + 0.20 * Math.sin(animTick * 0.45));
        BufferedImage fireball = assets.fireballFrames[(animTick / 3) % assets.fireballFrames.length];

        for (Position pos : snapshot.warningTiles()) {
            int x = ox + pos.col() * TILE_SIZE;
            int y = oy + pos.row() * TILE_SIZE;

            g2.setColor(new Color(255, 65, 45, Math.round(alpha * 255)));
            g2.fillRect(x + 2, y + 2, TILE_SIZE - 4, TILE_SIZE - 4);
            g2.setColor(new Color(255, 210, 65, 220));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(x + 3, y + 3, TILE_SIZE - 6, TILE_SIZE - 6);

            SpriteAssets.drawCenteredPixelArt(g2, fireball, x, y, TILE_SIZE, TILE_SIZE, 0.55);
        }
    }

    private void drawPowerUp(Graphics2D g2, PowerUp pu, int ox, int oy) {
        Position pos = pu.getPosition();
        int x = ox + pos.col() * TILE_SIZE;
        int y = oy + pos.row() * TILE_SIZE;
        int bobOffset = (int) Math.round(Math.sin(animTick * 0.2 + pos.row() + pos.col()) * 3.0);

        Color glowColor = switch (pu.getType()) {
            case EXTRA_BOMB -> new Color(110, 210, 255, 95);
            case BLAST_RANGE -> new Color(255, 110, 80, 105);
            case SPEED_UP -> new Color(110, 255, 145, 100);
            case REMOTE_DETONATOR -> new Color(255, 215, 75, 115);
            case EXTRA_LIFE -> new Color(255, 95, 130, 110);
        };

        g2.setColor(glowColor);
        g2.fillOval(x + 9, y + 9 + bobOffset, TILE_SIZE - 18, TILE_SIZE - 18);

        BufferedImage icon = getPowerUpIcon(pu.getType());
        SpriteAssets.drawCenteredPixelArt(g2, icon, x, y + bobOffset, TILE_SIZE, TILE_SIZE, 0.62);

        // Mini label badge di sudut kanan bawah agar langsung dikenali
        g2.setColor(new Color(14, 24, 19, 200));
        g2.fillRoundRect(x + TILE_SIZE - 17, y + TILE_SIZE - 16, 14, 13, 4, 4);
        g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 10));
        g2.setColor(Color.WHITE);
        g2.drawString(String.valueOf(pu.getType().getSymbol()), x + TILE_SIZE - 13, y + TILE_SIZE - 6);
    }

    private BufferedImage getPowerUpIcon(PowerUpType type) {
        return switch (type) {
            case EXTRA_BOMB -> assets.bombOutline;
            case BLAST_RANGE -> assets.redOrbIcon;
            case SPEED_UP -> assets.greenOrbIcon;
            case REMOTE_DETONATOR -> assets.remoteSwitchBlue;
            case EXTRA_LIFE -> assets.heartIcon;
        };
    }

    private void drawBomb(Graphics2D g2, Bomb bomb, int ox, int oy) {
        Position pos = bomb.getPosition();
        int x = ox + pos.col() * TILE_SIZE;
        int y = oy + pos.row() * TILE_SIZE;

        drawGroundShadow(g2, x, y, 0.62);

        double pulse = 1.0 + 0.08 * Math.sin(animTick * 0.45);
        if (bomb.getType() == BombType.PUMPED) {
            g2.setColor(new Color(255, 90, 45, 95));
            g2.fillOval(x + 5, y + 5, TILE_SIZE - 10, TILE_SIZE - 10);
            BufferedImage frame = assets.bombLighted[(animTick / 2) % assets.bombLighted.length];
            SpriteAssets.drawCenteredPixelArt(g2, frame, x, y - 2, TILE_SIZE, TILE_SIZE, 0.90 * pulse);
            drawBadge(g2, "P", x + TILE_SIZE - 16, y + 4, new Color(220, 62, 42));
        } else if (bomb.getType() == BombType.REMOTE) {
            g2.setColor(new Color(70, 220, 245, 90));
            g2.fillOval(x + 7, y + 7, TILE_SIZE - 14, TILE_SIZE - 14);
            SpriteAssets.drawCenteredPixelArt(g2, assets.bombIdle, x, y, TILE_SIZE, TILE_SIZE, 0.78);
            BufferedImage sw = ((animTick / 8) % 2 == 0) ? assets.remoteSwitchBlue : assets.remoteSwitchOrange;
            SpriteAssets.drawCenteredPixelArt(g2, sw, x + 12, y - 10, 24, 24, 0.80);
            drawBadge(g2, "R", x + TILE_SIZE - 16, y + 4, new Color(36, 158, 195));
        } else {
            BufferedImage frame = assets.bombLighted[(animTick / 3) % assets.bombLighted.length];
            SpriteAssets.drawCenteredPixelArt(g2, frame, x, y - 1, TILE_SIZE, TILE_SIZE, 0.80 * pulse);
        }
    }

    private void drawExplosions(Graphics2D g2, int ox, int oy) {
        if (snapshot.explosionTiles().isEmpty()) {
            return;
        }
        BufferedImage flame = assets.torchFire[(animTick / 2) % assets.torchFire.length];

        for (Position pos : snapshot.explosionTiles()) {
            int x = ox + pos.col() * TILE_SIZE;
            int y = oy + pos.row() * TILE_SIZE;
            float cx = x + TILE_SIZE / 2f;
            float cy = y + TILE_SIZE / 2f;

            RadialGradientPaint radial = new RadialGradientPaint(
                    new Point2D.Float(cx, cy),
                    TILE_SIZE * 0.56f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{
                            new Color(255, 250, 170, 235),
                            new Color(255, 130, 35, 210),
                            new Color(220, 35, 20, 40)
                    }
            );
            g2.setPaint(radial);
            g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);

            SpriteAssets.drawCenteredPixelArt(g2, flame, x, y, TILE_SIZE, TILE_SIZE, 0.78);
        }
    }

    private void drawEnemy(Graphics2D g2, Enemy enemy, int ox, int oy) {
        Position pos = enemy.getPosition();
        int x = ox + pos.col() * TILE_SIZE;
        int y = oy + pos.row() * TILE_SIZE;
        int frame = animTick / 5;

        if (enemy instanceof Draco draco) {
            drawDraco(g2, draco, x, y, frame);
            return;
        }

        drawGroundShadow(g2, x, y, 0.62);
        Direction dir = lastEnemyDirections.getOrDefault(enemy, Direction.DOWN);

        if (enemy instanceof PatrolEnemy) {
            SpriteAssets.drawCenteredPixelArt(g2, assets.getPatrolSprite(dir, frame),
                    x, y - 2, TILE_SIZE, TILE_SIZE, 0.88);
        } else if (enemy instanceof ChaseEnemy) {
            SpriteAssets.drawCenteredPixelArt(g2, assets.getChaseSprite(dir, frame),
                    x, y - 2, TILE_SIZE, TILE_SIZE, 0.90);
        } else {
            SpriteAssets.drawCenteredPixelArt(g2, assets.getPatrolSprite(dir, frame),
                    x, y - 2, TILE_SIZE, TILE_SIZE, 0.85);
        }
    }

    private void drawDraco(Graphics2D g2, Draco draco, int x, int y, int frame) {
        // Aura Boss Draco
        Color auraColor;
        if (draco.isVulnerable()) {
            auraColor = new Color(80, 225, 255, 115);
        } else if (draco.getPhase() == BossPhase.PHASE_TWO) {
            auraColor = new Color(255, 195, 45, 115);
        } else {
            auraColor = new Color(255, 65, 55, 95);
        }
        g2.setColor(auraColor);
        g2.fillOval(x - 4, y - 2, TILE_SIZE + 8, TILE_SIZE + 6);

        drawGroundShadow(g2, x, y + 4, 0.85);

        BufferedImage sprite;
        if (draco.isVulnerable()) {
            sprite = assets.dracoVulnerable[frame % assets.dracoVulnerable.length];
        } else if (draco.getPhase() == BossPhase.PHASE_TWO) {
            BufferedImage[] bank = (draco.isWarning() || draco.isAttacking())
                    ? assets.dracoPhase2Atk : assets.dracoPhase2Idle;
            sprite = bank[frame % bank.length];
        } else {
            BufferedImage[] bank = (draco.isWarning() || draco.isAttacking())
                    ? assets.dracoPhase1Atk : assets.dracoPhase1Idle;
            sprite = bank[frame % bank.length];
        }

        // Boss dirender sedikit lebih besar agar terasa megah
        int bossSize = (int) Math.round(TILE_SIZE * 1.25);
        int bx = x - (bossSize - TILE_SIZE) / 2;
        int by = y - (bossSize - TILE_SIZE) + 2;
        SpriteAssets.drawPixelArt(g2, sprite, bx, by, bossSize, bossSize);

        // Mini HP bar di atas Boss Draco
        int barW = TILE_SIZE;
        int barH = 6;
        int barX = x;
        int barY = Math.max(2, by - 8);
        g2.setColor(new Color(20, 12, 14, 210));
        g2.fillRoundRect(barX - 1, barY - 1, barW + 2, barH + 2, 4, 4);

        double ratio = Math.max(0.0, Math.min(1.0, (double) draco.getHealth() / Math.max(1, draco.getMaxHealth())));
        g2.setColor(draco.isVulnerable() ? new Color(86, 224, 245) : new Color(235, 70, 58));
        g2.fillRoundRect(barX, barY, (int) Math.round(barW * ratio), barH, 3, 3);
    }

    private void drawPlayer(Graphics2D g2, Player player, int ox, int oy) {
        Position pos = player.getPosition();
        int x = ox + pos.col() * TILE_SIZE;
        int y = oy + pos.row() * TILE_SIZE;

        // Efek kedip halus saat invulnerable (F01.2.2)
        if (player.isInvulnerable() && ((animTick / 2) % 2 == 0)) {
            Composite prev = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            drawPlayerSprite(g2, player, x, y);
            g2.setComposite(prev);
        } else {
            drawPlayerSprite(g2, player, x, y);
        }
    }

    private void drawPlayerSprite(Graphics2D g2, Player player, int x, int y) {
        drawGroundShadow(g2, x, y, 0.60);
        boolean moving = playerWalkTicks > 0;
        int frame = animTick / (moving ? 3 : 6);
        BufferedImage sprite = assets.getPlayerSprite(player.getDirection(), frame, moving);
        SpriteAssets.drawCenteredPixelArt(g2, sprite, x, y - 3, TILE_SIZE, TILE_SIZE, 0.94);
    }

    private void drawGroundShadow(Graphics2D g2, int x, int y, double widthRatio) {
        int sw = (int) Math.round(TILE_SIZE * widthRatio);
        int sh = Math.max(8, TILE_SIZE / 5);
        int sx = x + (TILE_SIZE - sw) / 2;
        int sy = y + TILE_SIZE - sh - 3;
        g2.setColor(new Color(12, 24, 15, 95));
        g2.fillOval(sx, sy, sw, sh);
    }

    private void drawBadge(Graphics2D g2, String label, int x, int y, Color bg) {
        g2.setColor(bg);
        g2.fillRoundRect(x, y, 13, 13, 4, 4);
        g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 9));
        g2.setColor(Color.WHITE);
        g2.drawString(label, x + 3, y + 10);
    }

    private void drawStateOverlay(Graphics2D g2, int ox, int oy, int bw, int bh) {
        g2.setColor(new Color(10, 18, 14, 185));
        g2.fillRect(ox, oy, bw, bh);

        int cardW = 420;
        int cardH = 210;
        int cx = ox + (bw - cardW) / 2;
        int cy = oy + (bh - cardH) / 2;

        Color accent;
        String title;
        String subtitle;
        String hint;

        if (gameState == GameState.PAUSED) {
            accent = new Color(246, 200, 95);
            title = "PERMAINAN DIJEDA";
            subtitle = "Ambil napas sejenak di Green Garden";
            hint = "[P] Lanjutkan   |   [R] Restart   |   [Q / ESC] Menu Utama";
        } else if (gameState == GameState.WIN) {
            accent = new Color(98, 235, 145);
            title = "VICTORY!";
            subtitle = "Seluruh anomali & Boss Draco berhasil dikalahkan!";
            hint = "[R] Main Lagi   |   [Q / ENTER] Kembali ke Menu Utama";
        } else {
            accent = new Color(245, 98, 92);
            title = "GAME OVER";
            subtitle = "Investigasi di Nangor Falls terhenti.";
            hint = "[R] Coba Lagi   |   [Q / ENTER] Kembali ke Menu Utama";
        }

        g2.setColor(new Color(20, 36, 29, 242));
        g2.fillRoundRect(cx, cy, cardW, cardH, 16, 16);
        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(accent);
        g2.drawRoundRect(cx, cy, cardW, cardH, 16, 16);

        drawCenteredText(g2, title, cx, cy + 52, cardW, FontManager.getTitleFont(18f), accent);
        drawCenteredText(g2, subtitle, cx, cy + 84, cardW, FontManager.getBodyFont(20f),
                new Color(225, 238, 230));

        if (snapshot != null) {
            String stats = String.format("SKOR: %d  |  NYAWA: %d  |  WAKTU: %ds",
                    snapshot.score(), snapshot.lives(), snapshot.timeLeft());
            drawCenteredText(g2, stats, cx, cy + 126, cardW, FontManager.getUiFont(12f),
                    new Color(246, 200, 95));
        }

        drawCenteredText(g2, hint, cx, cy + 174, cardW, FontManager.getBodyFont(18f),
                new Color(175, 205, 188));
    }

    private void drawCenteredText(Graphics2D g2, String text, int x, int y, int width, Font font, Color color) {
        g2.setFont(font);
        g2.setColor(color);
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (width - fm.stringWidth(text)) / 2;
        g2.drawString(text, tx, y);
    }
}
