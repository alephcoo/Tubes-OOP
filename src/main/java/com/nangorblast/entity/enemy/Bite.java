package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;

public class Bite implements AttackPattern {
    private static final double COOLDOWN = 3.0;
    private static final int DAMAGE = 1;
    private static final int RANGE = 1;

    @Override
    public void warn(Player player) {
    }

    @Override
    public void execute(Draco boss, Player player) {
        if (boss == null || player == null) {
            return;
        }

        int distance =
                Math.abs(boss.getPosition().row()
                        - player.getPosition().row())
                + Math.abs(boss.getPosition().col()
                        - player.getPosition().col());

        if (distance <= RANGE) {
            player.takeDamage(DAMAGE);
        }
    }

    @Override
    public double getCooldown() {
        return COOLDOWN;
    }
}
