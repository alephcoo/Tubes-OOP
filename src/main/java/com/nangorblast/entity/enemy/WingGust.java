package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;

public class WingGust implements AttackPattern {
    private static final double COOLDOWN = 4.0;
    private static final int DAMAGE = 1;
    private static final int RANGE = 2;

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

        if (rowDistance <= RANGE && colDistance <= RANGE) {
            player.takeDamage(DAMAGE);
        }
    }

    @Override
    public double getCooldown() {
        return COOLDOWN;
    }
}
