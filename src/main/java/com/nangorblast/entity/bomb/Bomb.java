package com.nangorblast.entity.bomb;

import com.nangorblast.entity.Entity;
import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Position;

/**
 * Basis semua jenis bom.
 * PIC: Obert Chandra (18225039)
 * Fitur: F02
 */
public abstract class Bomb implements Entity {
    protected Position position;
    protected BombType type;
    protected Player owner;
    protected double fuseTime;
    protected int blastRange;
    protected boolean active;
    protected boolean triggered;

    public Bomb(Position position, BombType type, Player owner, double fuseTime, int blastRange) {
        this.position = position;
        this.type = type;
        this.owner = owner;
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
        this.active = true;
        this.triggered = false;
    }

    @Override
    public Position getPosition() {
        return position;
    }

    public BombType getType() {
        return type;
    }

    public Player getOwner() {
        return owner;
    }

    public double getFuseTime() {
        return fuseTime;
    }

    public int getBlastRange() {
        return blastRange;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    /**
     * Memperbarui hitung mundur bom berdasarkan deltaTime (detik).
     *
     * @param deltaTime selang waktu tick dalam detik
     * @return true jika bom siap meledak pada tick ini
     */
    public boolean update(double deltaTime) {
        if (!active) {
            return false;
        }
        if (triggered) {
            return true;
        }
        if (hasTimedFuse()) {
            fuseTime -= Math.max(0.0, deltaTime);
            if (fuseTime <= 0.0) {
                fuseTime = 0.0;
                triggered = true;
                return true;
            }
        }
        return false;
    }

    /**
     * Memicu bom agar segera meledak (untuk RemoteBomb maupun chain reaction).
     */
    public void trigger() {
        if (active) {
            this.triggered = true;
            this.fuseTime = 0.0;
        }
    }

    public void detonate() {
        trigger();
    }

    public void deactivate() {
        this.active = false;
    }

    public abstract boolean hasTimedFuse();

    public abstract boolean canDestroyReinforcedBlock();

    public abstract int getBaseDamage();

    public int getBossDamage() {
        return getBaseDamage();
    }
}