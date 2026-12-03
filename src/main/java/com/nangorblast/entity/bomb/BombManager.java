package com.nangorblast.entity.bomb;

import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Pengelola seluruh Bomb aktif, Explosion aktif, remote detonate, dan chain reaction.
 * PIC: Obert Chandra (18225039)
 * Fitur: F02, F03
 */
public class BombManager {
    public static final int DEFAULT_MAX_CHAIN_DEPTH = 10;

    private final List<Bomb> bombs;
    private final List<Explosion> explosions;
    private final int maxChainDepth;

    public BombManager() {
        this(DEFAULT_MAX_CHAIN_DEPTH);
    }

    public BombManager(int maxChainDepth) {
        this.bombs = new ArrayList<>();
        this.explosions = new ArrayList<>();
        this.maxChainDepth = Math.max(1, maxChainDepth);
    }

    public void addBomb(Bomb bomb) {
        if (bomb != null && bomb.isActive()) {
            bombs.add(bomb);
        }
    }

    public void update(double deltaTime, Map map, Player player, List<Enemy> enemies) {
        List<Bomb> newlyExploding = new ArrayList<>();

        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.update(deltaTime)) {
                newlyExploding.add(bomb);
            }
        }

        for (Bomb bomb : newlyExploding) {
            if (bomb.isActive()) {
                detonateSingleBomb(bomb, map, player, enemies, 0);
            }
        }

        Iterator<Bomb> bombIt = bombs.iterator();
        while (bombIt.hasNext()) {
            if (!bombIt.next().isActive()) {
                bombIt.remove();
            }
        }

        Iterator<Explosion> expIt = explosions.iterator();
        while (expIt.hasNext()) {
            Explosion exp = expIt.next();
            exp.applyEffects(map, player, enemies);
            if (!exp.update(deltaTime)) {
                expIt.remove();
            }
        }

        syncHazardTiles(map);
    }

    private void detonateSingleBomb(Bomb bomb, Map map, Player player, List<Enemy> enemies, int depth) {
        if (bomb == null || !bomb.isActive()) {
            return;
        }
        bomb.deactivate();
        if (bomb.getOwner() != null) {
            bomb.getOwner().onBombExploded();
        }

        Explosion explosion = new Explosion(bomb, map);
        explosion.applyEffects(map, player, enemies);
        explosions.add(explosion);

        triggerChain(explosion, map, player, enemies, depth + 1);
    }

    private void triggerChain(Explosion explosion, Map map, Player player, List<Enemy> enemies, int depth) {
        if (explosion == null || depth >= maxChainDepth) {
            return;
        }

        List<Bomb> chainedBombs = new ArrayList<>();
        for (Bomb candidate : bombs) {
            if (candidate.isActive() && explosion.containsTile(candidate.getPosition())) {
                candidate.trigger();
                chainedBombs.add(candidate);
            }
        }

        for (Bomb chained : chainedBombs) {
            if (chained.isActive()) {
                detonateSingleBomb(chained, map, player, enemies, depth);
            }
        }
    }

    public boolean detonateRemoteBombs(Player owner) {
        boolean anyTriggered = false;
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getType() == BombType.REMOTE
                    && (owner == null || bomb.getOwner() == owner)) {
                bomb.trigger();
                anyTriggered = true;
            }
        }
        return anyTriggered;
    }

    private void syncHazardTiles(Map map) {
        if (map == null) {
            return;
        }
        Set<Position> hazards = new HashSet<>();
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getPosition() != null) {
                hazards.add(bomb.getPosition());
            }
        }
        for (Explosion exp : explosions) {
            if (exp.isActive()) {
                hazards.addAll(exp.getAffectedTiles());
            }
        }
        map.updateHazardTiles(hazards);
    }

    public List<Bomb> getBombs() {
        return List.copyOf(bombs);
    }

    public List<Explosion> getExplosions() {
        return List.copyOf(explosions);
    }

    public Set<Position> getAllExplosionTiles() {
        Set<Position> tiles = new HashSet<>();
        for (Explosion exp : explosions) {
            if (exp.isActive()) {
                tiles.addAll(exp.getAffectedTiles());
            }
        }
        return tiles;
    }

    public void clear() {
        bombs.clear();
        explosions.clear();
    }
}