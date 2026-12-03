package com.nangorblast.entity.enemy;

import com.nangorblast.entity.Entity;
import com.nangorblast.entity.Damageable;
import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import com.nangorblast.world.grid.Direction;
import com.nangorblast.world.grid.Position;

public abstract class Enemy implements Entity, Damageable {
    protected Position position;
    protected int health;
    protected double speed;
    protected boolean active;

    public Enemy(Position position, int health, double speed) {
        this.position = position;
        this.health = health;
        this.speed = speed;
        this.active = true;
    }

    public abstract void update(Player player, Map map);

    public void move(Direction direction, Map map) {
        if (!active || direction == null || map == null) {
            return;
        }

        Position nextPosition = position.move(direction);

        if (map.isWalkable(nextPosition)) {
            position = nextPosition;
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (!active || amount <= 0) {
            return;
        }

        health -= amount;

        if (health <= 0) {
            health = 0;
            active = false;
        }
    }

    @Override
    public boolean isAlive() {
        return health > 0 && active;
    }

    @Override
    public Position getPosition() {
        return position;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    public int getHealth() {
        return health;
    }

    public double getSpeed() {
        return speed;
    }
}
