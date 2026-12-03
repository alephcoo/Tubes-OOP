package com.nangorblast.gui;

import com.nangorblast.world.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;


public final class SpriteAssets {

    private static final Logger log = LoggerFactory.getLogger(SpriteAssets.class);
    private static final int CELL = 16;

    // Tiles & Blocks (Green Garden)
    public final BufferedImage grassTile;
    public final BufferedImage wallTopTile;
    public final BufferedImage wallBrickTile;
    public final BufferedImage rockTile;
    public final BufferedImage destructibleBox;
    public final BufferedImage destructibleBush;
    public final BufferedImage treeTile;
    public final BufferedImage reinforcedStone;
    public final BufferedImage reinforcedBox;
    public final BufferedImage exitOpenTile;
    public final BufferedImage exitLockedTile;

    // Player (Deeper): [dirIndex][frame 0..3] -> 0:DOWN, 1:LEFT, 2:UP, 3:RIGHT
    public final BufferedImage[][] playerIdle;
    public final BufferedImage[][] playerWalk;
    public final BufferedImage[] charIdleDownFrames;

    // Enemies: [dirIndex][frame 0..3]
    public final BufferedImage[][] patrolWalk;
    public final BufferedImage[][] chaseWalk;
    public final BufferedImage[] slimeGreenFrames;

    // Boss Draco (Crimson Imp Phase 1, Enraged Gold Imp Phase 2, Vulnerable HIT, Fireball)
    public final BufferedImage[] dracoPhase1Idle;
    public final BufferedImage[] dracoPhase1Atk;
    public final BufferedImage[] dracoPhase2Idle;
    public final BufferedImage[] dracoPhase2Atk;
    public final BufferedImage[] dracoVulnerable;
    public final BufferedImage[] fireballFrames;

    // Bombs, Effects, Power-Ups, & HUD icons
    public final BufferedImage bombIdle;
    public final BufferedImage[] bombLighted;
    public final BufferedImage bombOutline;
    public final BufferedImage[] torchFire;
    public final BufferedImage heartIcon;
    public final BufferedImage redOrbIcon;
    public final BufferedImage greenOrbIcon;
    public final BufferedImage blueOrbIcon;
    public final BufferedImage goldenKeyIcon;
    public final BufferedImage remoteSwitchBlue;
    public final BufferedImage remoteSwitchOrange;

    private static SpriteAssets instance;

    public static synchronized SpriteAssets getInstance() {
        if (instance == null) {
            instance = new SpriteAssets();
        }
        return instance;
    }

    private SpriteAssets() {
        BufferedImage roomGreen = loadImage("/assets/tiles/room_green.png");
        this.grassTile = loadImage("/assets/tiles/grass.png");
        this.wallTopTile = safeCrop(roomGreen, 10 * CELL, 1 * CELL, CELL, CELL);
        this.wallBrickTile = safeCrop(roomGreen, 10 * CELL, 2 * CELL, CELL, CELL);
        this.rockTile = loadImage("/assets/tiles/rock.png");
        this.destructibleBox = loadImage("/assets/tiles/box.png");
        this.destructibleBush = loadImage("/assets/tiles/bush.png");
        this.treeTile = loadImage("/assets/tiles/tree.png");
        this.reinforcedStone = loadImage("/assets/tiles/rock2.png");
        this.reinforcedBox = loadImage("/assets/tiles/box_heavy.png");
        this.exitOpenTile = loadImage("/assets/tiles/exit_stairs.png");
        this.exitLockedTile = safeCrop(roomGreen, 7 * CELL, 2 * CELL, CELL, CELL);

        BufferedImage playerIdleSheet = loadImage("/assets/player/player_idle.png");
        BufferedImage playerWalkSheet = loadImage("/assets/player/player_walk.png");
        this.playerIdle = sliceDirections(playerIdleSheet, 0, 0, 4);
        this.playerWalk = sliceDirections(playerWalkSheet, 0, 0, 4);
        this.charIdleDownFrames = sliceStrip(loadImage("/assets/player/char_idle_down.png"), 6);

        // Green Mushroom (rows 13..16, cols 4..7 = WALK) untuk PatrolEnemy khas Green Garden
        BufferedImage mushroomSheet = loadImage("/assets/enemies/mushroom.png");
        this.patrolWalk = sliceDirections(mushroomSheet, 4, 13, 4);

        // Red-Eyed Shadow (rows 9..12, cols 4..7 = WALK) untuk ChaseEnemy
        BufferedImage shadowSheet = loadImage("/assets/enemies/shadow.png");
        this.chaseWalk = sliceDirections(shadowSheet, 4, 9, 4);
        this.slimeGreenFrames = sliceStrip(loadImage("/assets/enemies/slime_green.png"), 6);

        // Imp spritesheet untuk Boss Draco (row 1 = Red Imp, row 17 = Enraged Gold Imp)
        BufferedImage dracoSheet = loadImage("/assets/enemies/draco_imp.png");
        this.dracoPhase1Idle = sliceRow(dracoSheet, 0, 1, 4);
        this.dracoPhase1Atk = sliceRow(dracoSheet, 8, 1, 4);
        this.dracoPhase2Idle = sliceRow(dracoSheet, 0, 17, 4);
        this.dracoPhase2Atk = sliceRow(dracoSheet, 8, 17, 4);
        this.dracoVulnerable = sliceRow(dracoSheet, 16, 1, 4);
        this.fireballFrames = sliceRow(dracoSheet, 12, 1, 4);

        this.bombIdle = loadImage("/assets/items/bomb.png");
        BufferedImage bombLightedSheet = loadImage("/assets/items/bomb_lighted.png");
        this.bombLighted = sliceRow(bombLightedSheet, 0, 0, 4);
        this.bombOutline = loadImage("/assets/items/bomb_outline.png");

        BufferedImage torchSheet = loadImage("/assets/items/torch.png");
        this.torchFire = new BufferedImage[6];
        for (int i = 0; i < 6; i++) {
            this.torchFire[i] = safeCrop(torchSheet, i * 8, 0, 8, 10);
        }

        this.heartIcon = loadImage("/assets/items/heart.png");
        this.redOrbIcon = loadImage("/assets/items/red_orb.png");
        this.greenOrbIcon = loadImage("/assets/items/green_orb.png");
        this.blueOrbIcon = loadImage("/assets/items/blue_orb.png");
        this.goldenKeyIcon = loadImage("/assets/items/golden_key.png");

        BufferedImage switchSheet = loadImage("/assets/items/switch_remote.png");
        this.remoteSwitchBlue = safeCrop(switchSheet, 0, 0, 10, 16);
        this.remoteSwitchOrange = safeCrop(switchSheet, 10, 0, 10, 16);

        log.info("Seluruh aset pixel-art GUI berhasil dimuat");
    }

    public BufferedImage getPlayerSprite(Direction dir, int frame, boolean moving) {
        int row = directionIndex(dir);
        BufferedImage[][] bank = moving ? playerWalk : playerIdle;
        return bank[row][Math.floorMod(frame, bank[row].length)];
    }

    public BufferedImage getPatrolSprite(Direction dir, int frame) {
        int row = directionIndex(dir);
        return patrolWalk[row][Math.floorMod(frame, patrolWalk[row].length)];
    }

    public BufferedImage getChaseSprite(Direction dir, int frame) {
        int row = directionIndex(dir);
        return chaseWalk[row][Math.floorMod(frame, chaseWalk[row].length)];
    }

    public static int directionIndex(Direction dir) {
        if (dir == null) {
            return 0;
        }
        return switch (dir) {
            case DOWN -> 0;
            case LEFT -> 1;
            case UP -> 2;
            case RIGHT -> 3;
        };
    }

    /**
     * Merender sprite pixel-art secara tajam (nearest-neighbor) dengan menjaga aspek rasio.
     */
    public static void drawPixelArt(Graphics2D g2, BufferedImage img, int x, int y, int width, int height) {
        if (img == null) {
            return;
        }
        Object prevInterp = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(img, x, y, width, height, null);
        if (prevInterp != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, prevInterp);
        }
    }

    /**
     * Merender sprite pixel-art rata tengah di dalam kotak target sambil mempertahankan rasio asli.
     */
    public static void drawCenteredPixelArt(Graphics2D g2, BufferedImage img,
                                            int boxX, int boxY, int boxW, int boxH, double scaleFactor) {
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
            return;
        }
        double aspect = (double) img.getWidth() / img.getHeight();
        int targetH = (int) Math.round(boxH * scaleFactor);
        int targetW = (int) Math.round(targetH * aspect);
        if (targetW > boxW * scaleFactor) {
            targetW = (int) Math.round(boxW * scaleFactor);
            targetH = (int) Math.round(targetW / aspect);
        }
        int drawX = boxX + (boxW - targetW) / 2;
        int drawY = boxY + (boxH - targetH) / 2;
        drawPixelArt(g2, img, drawX, drawY, targetW, targetH);
    }

    private BufferedImage[][] sliceDirections(BufferedImage sheet, int startCol, int startRow, int frames) {
        BufferedImage[][] result = new BufferedImage[4][frames];
        for (int dir = 0; dir < 4; dir++) {
            result[dir] = sliceRow(sheet, startCol, startRow + dir, frames);
        }
        return result;
    }

    private BufferedImage[] sliceRow(BufferedImage sheet, int startCol, int row, int frames) {
        BufferedImage[] rowFrames = new BufferedImage[frames];
        for (int f = 0; f < frames; f++) {
            rowFrames[f] = safeCrop(sheet, (startCol + f) * CELL, row * CELL, CELL, CELL);
        }
        return rowFrames;
    }

    private BufferedImage[] sliceStrip(BufferedImage sheet, int frameCount) {
        BufferedImage[] frames = new BufferedImage[frameCount];
        if (sheet == null || frameCount <= 0) {
            return frames;
        }
        int fw = sheet.getWidth() / frameCount;
        int fh = sheet.getHeight();
        for (int i = 0; i < frameCount; i++) {
            frames[i] = safeCrop(sheet, i * fw, 0, fw, fh);
        }
        return frames;
    }

    private BufferedImage safeCrop(BufferedImage sheet, int x, int y, int w, int h) {
        if (sheet == null || x < 0 || y < 0 || x + w > sheet.getWidth() || y + h > sheet.getHeight()) {
            return null;
        }
        return sheet.getSubimage(x, y, w, h);
    }

    private BufferedImage loadImage(String resourcePath) {
        try (InputStream in = SpriteAssets.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                log.warn("Resource gambar tidak ditemukan: {}", resourcePath);
                return null;
            }
            return ImageIO.read(in);
        } catch (IOException e) {
            log.error("Gagal membaca aset gambar {}: {}", resourcePath, e.getMessage());
            return null;
        }
    }
}
