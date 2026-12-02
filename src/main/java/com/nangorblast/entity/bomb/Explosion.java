package com.nangorblast.entity.bomb;

import com.nangorblast.block.Block;
import com.nangorblast.entity.Damageable;
import com.nangorblast.entity.Entity;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Efek ledakan bom beserta jangkauan 4 arah dan penerapan damage.
 * PIC: Obert Chandra (18225039)
 * Fitur: F03
 */
public class Explosion {
    public static final double DURATION = 0.5;

    private final Position position;
    private final int blastRange;
    private double duration;
    private final Player owner;
    private final BombType sourceType;
    private final int baseDamage;
    private boolean active;
    private final Set<Position> affectedTiles;
    private final Set<Position> terminalBlockTiles;
    private final Set<Damageable> hitEntities;
    private boolean blocksProcessed;

    public Explosion(Bomb sourceBomb, Map map) {
        this.position = sourceBomb.getPosition();
        this.blastRange = sourceBomb.getBlastRange();
        this.duration = DURATION;
        this.owner = sourceBomb.getOwner();
        this.sourceType = sourceBomb.getType();
        this.baseDamage = sourceBomb.getBaseDamage();
        this.active = true;
        this.affectedTiles = new HashSet<>();
        this.terminalBlockTiles = new HashSet<>();
        this.hitEntities = new HashSet<>();
        this.blocksProcessed = false;
        calculateSpread(map);
    }

    public Position getPosition() {
        return position;
    }

    public Player getOwner() {
        return owner;
    }

    public BombType getSourceType() {
        return sourceType;
    }

    public Set<Position> getAffectedTiles() {
        return Collections.unmodifiableSet(affectedTiles);
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Menghitung sebaran ledakan pada pusat dan 4 arah ortogonal (UP, DOWN, LEFT, RIGHT).
     * Ledakan berhenti saat menabrak blok; blok yang dapat dihancurkan oleh sourceType
     * dimasukkan ke area ledakan lalu menghentikan rambatan ke tile berikutnya.
     */
    private void calculateSpread(Map map) {
        if (position == null) {
            return;
        }
        affectedTiles.add(position);
        if (map == null || map.getGrid() == null) {
            return;
        }

        for (Direction dir : Direction.values()) {
            Position current = position;
            for (int step = 1; step <= blastRange; step++) {
                current = current.move(dir);
                if (!map.getGrid().isValidPosition(current)) {
                    break;
                }

                Block block = map.getBlockAt(current);
                if (block != null) {
                    if (block.isDestructibleBy(sourceType)) {
                        affectedTiles.add(current);
                        terminalBlockTiles.add(current);
                    }
                    break;
                }

                affectedTiles.add(current);
            }
        }
    }

    /**
     * Menerapkan efek kehancuran blok (satu kali saat awal ledakan) serta damage
     * kepada Player, Enemy, dan Boss yang berada di dalam area ledakan.
     */
    public void applyEffects(Map map, Player player, List<Enemy> enemies) {
        if (!active) {
            return;
        }

        if (!blocksProcessed && map != null) {
            for (Position tile : terminalBlockTiles) {
                map.destroyBlock(tile, sourceType);
            }
            blocksProcessed = true;
        }

        if (player != null && player.isAlive() && !player.isRespawnPending()
                && containsTile(player.getPosition())) {
            if (tryDamage(player)) {
                player.takeDamage(1);
            }
        }

        if (enemies != null) {
            for (Enemy enemy : enemies) {
                if (enemy == null) {
                    continue;
                }
                if (enemy instanceof Entity entity && !entity.isActive()) {
                    continue;
                }
                if (enemy instanceof Entity entity && enemy instanceof Damageable target) {
                    if (target.isAlive() && containsTile(entity.getPosition()) && tryDamage(target)) {
                        target.takeDamage(baseDamage);
                    }
                }
            }
        }
    }

    /**
     * Memperbarui sisa durasi efek ledakan (0.5 detik).
     *
     * @param deltaTime selang waktu tick dalam detik
     * @return true jika ledakan masih aktif
     */
    public boolean update(double deltaTime) {
        if (!active) {
            return false;
        }
        duration -= Math.max(0.0, deltaTime);
        if (duration <= 0.0) {
            duration = 0.0;
            active = false;
        }
        return active;
    }

    public boolean containsTile(Position pos) {
        return pos != null && affectedTiles.contains(pos);
    }

    private boolean tryDamage(Damageable target) {
        if (target == null || hitEntities.contains(target)) {
            return false;
        }
        hitEntities.add(target);
        return true;
    }
}