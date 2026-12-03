package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

public abstract class BossEnemy extends Enemy {

    public static final int DEFAULT_MAX_HEALTH = 8;

    protected int maxHealth = DEFAULT_MAX_HEALTH;
    protected BossPhase phase;
    protected Direction direction;
    protected double attackCooldown;
    protected boolean vulnerable;

    public BossEnemy(Position position, double speed) {
        super(position, DEFAULT_MAX_HEALTH, speed);

        this.phase = BossPhase.PHASE_ONE;
        this.direction = Direction.LEFT;
        this.attackCooldown = 0;
        this.vulnerable = false;
    }

    @Override
    public abstract void update(Player player, Map map);

    public boolean isVulnerable() {
        return vulnerable;
    }

    @Override
    public void takeDamage(int amount) {
        if (!active || !vulnerable || amount <= 0) {
            return;
        }

        super.takeDamage(amount);

        if (health <= maxHealth / 2) {
            changePhase();
        }
    }

    public void changePhase() {
        if (health <= maxHealth / 2) {
            phase = BossPhase.PHASE_TWO;
        }
    }

    public abstract AttackPattern selectAttack();

    public BossPhase getPhase() {
        return phase;
    }

    public Direction getDirection() {
        return direction;
    }

    public void setDirection(Direction direction) {
        if (direction != null) {
            this.direction = direction;
        }
    }

    protected void setPosition(Position newPosition) {
        if (newPosition != null) {
            this.position = newPosition;
        }
    }

    public int getMaxHealth() {
        return maxHealth;
    }
}
