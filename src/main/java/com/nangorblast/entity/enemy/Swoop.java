package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;

public class Swoop implements AttackPattern {
    private static final double COOLDOWN = 6.0;
    private static final int DAMAGE = 2;
    private static final int RANGE = 3;

    @Override
    public void warn(Player player) {
    }

    @Override
    public void execute(Draco boss, Player player) {
        if (boss == null || player == null) {
            return;
        }

        int rowDistance = Math.abs(
                boss.getPosition().row()
                - player.getPosition().row()
        );

        int colDistance = Math.abs(
                boss.getPosition().col()
                - player.getPosition().col()
        );

        int distance = rowDistance + colDistance;

        if (distance <= RANGE) {
            player.takeDamage(DAMAGE);
        }
    }

    @Override
    public double getCooldown() {
        return COOLDOWN;
    }
}
