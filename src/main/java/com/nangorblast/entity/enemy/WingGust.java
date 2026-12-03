package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.LinkedHashSet;
import java.util.Set;

public class WingGust implements AttackPattern {

    @Override
    public void warn(Player player) {
        // Area warning dikunci melalui computeTargetTiles() saat Draco.startWarning()
    }

    @Override
    public void execute(Draco boss, Player player) {
        if (boss == null || player == null || boss.getPosition() == null || player.getPosition() == null) {
            return;
        }
        int radius = getRadius(boss.getPhase());
        int dr = Math.abs(boss.getPosition().row() - player.getPosition().row());
        int dc = Math.abs(boss.getPosition().col() - player.getPosition().col());
        if ((dr > 0 || dc > 0) && dr <= radius && dc <= radius) {
            player.takeDamage(1);
        }
    }

    @Override
    public Set<Position> computeTargetTiles(Draco boss, Direction lockedDirection, Position lockedTarget, Map map) {
        Set<Position> tiles = new LinkedHashSet<>();
        if (boss == null || boss.getPosition() == null || map == null) {
            return tiles;
        }
        int radius = getRadius(boss.getPhase());
        Position origin = boss.getPosition();
        for (int dr = -radius; dr <= radius; dr++) {
            for (int dc = -radius; dc <= radius; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                Position p = new Position(origin.row() + dr, origin.col() + dc);
                if (map.isWalkable(p)) {
                    tiles.add(p);
                }
            }
        }
        return tiles;
    }

    private int getRadius(BossPhase phase) {
        return (phase == BossPhase.PHASE_TWO) ? 2 : 1;
    }

    @Override
    public double getDuration(BossPhase phase) {
        return 1.0;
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
