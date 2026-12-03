package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.Set;

/**
 * Kontrak Strategy Pattern untuk seluruh pola serangan Boss Draco (F05.3.1 & F05.3.2).
 */
public interface AttackPattern {

    double STANDARD_COOLDOWN = 5.0;

    void warn(Player player);

    void execute(Draco boss, Player player);

    default void execute(Draco boss, Player player, Map map, Set<Position> lockedTiles, Position lockedTarget) {
        if (boss == null || player == null) {
            return;
        }
        if (lockedTiles != null && player.isActive() && lockedTiles.contains(player.getPosition())) {
            player.takeDamage(1);
        }
    }

    /**
     * Memeriksa apakah pola serangan ini memenuhi syarat jarak/posisi terhadap Player.
     */
    default boolean canUse(Draco boss, Player player, Map map) {
        return boss != null && player != null;
    }

    /**
     * Menghitung area tile yang akan terkena serangan saat Warning dimulai
     * (dikunci hingga serangan selesai sesuai F05.3.1 poin 5).
     */
    Set<Position> computeTargetTiles(Draco boss, Direction lockedDirection, Position lockedTarget, Map map);

    /**
     * Durasi aktif serangan berdasarkan fase Boss (F05.3.2).
     */
    double getDuration(BossPhase phase);

    /**
     * Apakah menyelesaikan serangan ini membuat Draco memasuki kondisi vulnerable 4 detik (F05.3.2).
     * Untuk Draco: hanya Fire Breath dan Swoop yang mengembalikan true.
     */
    boolean grantsVulnerability();

    /**
     * Durasi cooldown setelah serangan selesai (F05.3.1 poin 7: 5 detik).
     */
    default double getCooldown() {
        return STANDARD_COOLDOWN;
    }
}
