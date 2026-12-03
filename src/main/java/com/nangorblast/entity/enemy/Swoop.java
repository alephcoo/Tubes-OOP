package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.LinkedHashSet;
import java.util.Set;

public class Swoop implements AttackPattern {

    @Override
    public void warn(Player player) {
        // Area warning dikunci melalui computeTargetTiles() saat Draco.startWarning()
    }

    @Override
    public boolean canUse(Draco boss, Player player, Map map) {
        if (boss == null || player == null || boss.getPosition() == null || player.getPosition() == null) {
            return false;
        }
        Position bp = boss.getPosition();
        Position pp = player.getPosition();
        boolean sameLine = (bp.row() == pp.row() || bp.col() == pp.col()) && !bp.equals(pp);
        if (!sameLine) {
            return false;
        }
        if (map == null) {
            return true;
        }
        Direction dir = Draco.directionToward(bp, pp);
        return !computeTargetTiles(boss, dir, pp, map).isEmpty();
    }

    @Override
    public void execute(Draco boss, Player player) {
        if (boss == null || player == null || boss.getPosition() == null || player.getPosition() == null) {
            return;
        }
        Position bp = boss.getPosition();
        Position pp = player.getPosition();
        if (bp.row() == pp.row() || bp.col() == pp.col()) {
            player.takeDamage(1);
        }
    }

    @Override
    public void execute(Draco boss, Player player, Map map, Set<Position> lockedTiles, Position lockedTarget) {
        if (boss == null || player == null) {
            return;
        }
        // Cek apakah Player berada di jalur terjangan
        if (lockedTiles != null && player.isActive() && lockedTiles.contains(player.getPosition())) {
            player.takeDamage(1);
        }
        // Pindahkan Draco ke tile terjauh yang valid di jalur swoop
        Position destination = null;
        if (lockedTiles != null) {
            for (Position step : lockedTiles) {
                if (map == null || map.isWalkable(step)) {
                    destination = step;
                } else {
                    break;
                }
            }
        }
        if (destination != null) {
            boss.setPosition(destination);
        }
    }

    @Override
    public Set<Position> computeTargetTiles(Draco boss, Direction lockedDirection, Position lockedTarget, Map map) {
        Set<Position> tiles = new LinkedHashSet<>();
        if (boss == null || boss.getPosition() == null || lockedDirection == null || map == null) {
            return tiles;
        }
        Position cursor = boss.getPosition().move(lockedDirection);
        while (map.isWalkable(cursor)) {
            tiles.add(cursor);
            if (cursor.equals(lockedTarget)) {
                break;
            }
            cursor = cursor.move(lockedDirection);
        }
        return tiles;
    }

    @Override
    public double getDuration(BossPhase phase) {
        return (phase == BossPhase.PHASE_TWO) ? 0.5 : 1.0;
    }

    @Override
    public boolean grantsVulnerability() {
        return true;
    }

    @Override
    public double getCooldown() {
        return STANDARD_COOLDOWN;
    }
}
