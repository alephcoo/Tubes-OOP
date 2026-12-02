package com.nangorblast.entity.bomb;

import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.ArrayList;
import java.util.Collections;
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

    /**
     * Memperbarui seluruh bom dan ledakan aktif dalam satu tick game loop,
     * memproses reaksi berantai hingga maxChainDepth, dan memperbarui hazard tiles pada map.
     */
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

    /**
     * Meledakkan seluruh RemoteBomb aktif milik owner.
     */
    public boolean detonateRemoteBombs(Player owner, Map map, Player player, List<Enemy> enemies) {
        boolean anyDetonated = false;
        List<Bomb> remoteTargets = new ArrayList<>();

        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getType() == BombType.REMOTE) {
                if (owner == null || bomb.getOwner() == owner) {
                    bomb.trigger();
                    remoteTargets.add(bomb);
                }
            }
        }

        for (Bomb target : remoteTargets) {
            if (target.isActive()) {
                detonateSingleBomb(target, map, player, enemies, 0);
                anyDetonated = true;
            }
        }

        syncHazardTiles(map);
        return anyDetonated;
    }

    public boolean detonateRemoteBombs(Player owner, Map map) {
        return detonateRemoteBombs(owner, map, owner, List.of());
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
        return Collections.unmodifiableList(bombs);
    }

    public List<Explosion> getExplosions() {
        return Collections.unmodifiableList(explosions);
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