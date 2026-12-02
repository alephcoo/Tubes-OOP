package com.nangorblast.entity.bomb;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Position;

/**
 * Bom standar dengan timer 3.0 detik.
 * PIC: Obert Chandra (18225039)
 * Fitur: F02.1
 */
public class NormalBomb extends Bomb {
    public static final double FUSE_TIME = 3.0;

    public NormalBomb(Position position, Player owner) {
        super(
            position,
            BombType.NORMAL,
            owner,
            FUSE_TIME,
            owner != null ? owner.getBlastRange() : 1
        );
    }

    @Override
    public boolean hasTimedFuse() {
        return true;
    }

    @Override
    public boolean canDestroyReinforcedBlock() {
        return false;
    }

    @Override
    public int getBaseDamage() {
        return 1;
    }
}