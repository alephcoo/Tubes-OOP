package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;

public interface AttackPattern {

    void warn(Player player);

    void execute(Draco boss, Player player);

    double getCooldown();
}
