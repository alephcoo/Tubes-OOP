package com.nangorblast.entity.bomb;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Position;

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