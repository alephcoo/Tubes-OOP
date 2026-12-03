package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.LinkedHashSet;
import java.util.Set;


public class Bite implements AttackPattern {

    @Override
    public void warn(Player player) {
        // Area warning dikunci melalui computeTargetTiles() saat Draco.startWarning()
    }

    @Override
    public boolean canUse(Draco boss, Player player, Map map) {
        if (boss == null || player == null || boss.getPosition() == null || player.getPosition() == null) {
            return false;
        }
        int maxRange = getRange(boss.getPhase());
        Position bp = boss.getPosition();
        Position pp = player.getPosition();
        int dr = Math.abs(bp.row() - pp.row());
        int dc = Math.abs(bp.col() - pp.col());
        boolean alignedInRange = (dr == 0 && dc >= 1 && dc <= maxRange)
                || (dc == 0 && dr >= 1 && dr <= maxRange);
        if (!alignedInRange) {
            return false;
        }
        if (map == null) {
            return true;
        }
        Direction dir = Draco.directionToward(bp, pp);
        return computeTargetTiles(boss, dir, pp, map).contains(pp);
    }

    @Override
    public void execute(Draco boss, Player player) {
        if (boss == null || player == null || boss.getPosition() == null || player.getPosition() == null) {
            return;
        }
        int maxRange = getRange(boss.getPhase());
        int dist = Math.abs(boss.getPosition().row() - player.getPosition().row())
                + Math.abs(boss.getPosition().col() - player.getPosition().col());
        if (dist <= maxRange) {
            player.takeDamage(1);
        }
    }

    @Override
    public Set<Position> computeTargetTiles(Draco boss, Direction lockedDirection, Position lockedTarget, Map map) {
        Set<Position> tiles = new LinkedHashSet<>();
        if (boss == null || boss.getPosition() == null || lockedDirection == null || map == null) {
            return tiles;
        }
        int maxRange = getRange(boss.getPhase());
        Position cursor = boss.getPosition();
        for (int step = 1; step <= maxRange; step++) {
            cursor = cursor.move(lockedDirection);
            if (!map.isWalkable(cursor)) {
                break;
            }
            tiles.add(cursor);
        }
        return tiles;
    }

    private int getRange(BossPhase phase) {
        return (phase == BossPhase.PHASE_TWO) ? 2 : 1;
    }

    @Override
    public double getDuration(BossPhase phase) {
        return 0.75;
    }

    @Override
    public boolean grantsVulnerability() {
        return false;
    }

    @Override
    public double getCooldown() {
        return STANDARD_COOLDOWN;
    }
}
