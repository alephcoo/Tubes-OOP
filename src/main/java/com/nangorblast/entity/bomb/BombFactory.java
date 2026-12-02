package com.nangorblast.entity.bomb;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Position;

/**
 * Factory pembentukan jenis Bomb sesuai BombType.
 * PIC: Obert Chandra (18225039)
 * Fitur: F02
 */
public class BombFactory {
    private BombFactory() {
    }

    public static Bomb createBomb(BombType type, Position position, Player owner) {
        if (type == null) {
            return new NormalBomb(position, owner);
        }
        return switch (type) {
            case PUMPED -> new PumpedBomb(position, owner);
            case REMOTE -> new RemoteBomb(position, owner);
            case NORMAL -> new NormalBomb(position, owner);
        };
    }
}