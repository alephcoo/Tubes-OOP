package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.LinkedHashSet;
import java.util.Set;

public class FireBreath implements AttackPattern {

    @Override
    public void warn(Player player) {
        // Area warning dikunci melalui computeTargetTiles() saat Draco.startWarning()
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
    public Set<Position> computeTargetTiles(Draco boss, Direction lockedDirection, Position lockedTarget, Map map) {
        Set<Position> tiles = new LinkedHashSet<>();
        if (boss == null || boss.getPosition() == null || lockedDirection == null || map == null) {
            return tiles;
        }
        Position cursor = boss.getPosition().move(lockedDirection);
        while (map.isWalkable(cursor)) {
            tiles.add(cursor);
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
