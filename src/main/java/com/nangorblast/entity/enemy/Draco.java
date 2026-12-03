package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import com.nangorblast.world.grid.Position;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Draco extends BossEnemy {
    private final int phaseTwoThreshold = 4;
    private final double warningDuration = 1.0;
    private final double vulnerableDuration = 4.0;
    private double warningTimer;
    private double vulnerabilityTimer;
    private double cooldownTimer;
    private AttackPattern currentAttack;
    private boolean warning;
    private boolean attacking;
    private final List<AttackPattern> attacks;
    private final Random random;
    private long lastUpdateTime;

    public Draco(Position position) {
        super(position, 1.0);

        this.attacks = new ArrayList<>();
        this.random = new Random();

        attacks.add(new FireBreath());
        attacks.add(new Bite());
        attacks.add(new Swoop());
        attacks.add(new WingGust());

        this.warningTimer = 0;
        this.vulnerabilityTimer = 0;
        this.cooldownTimer = 0;

        this.warning = false;
        this.attacking = false;

        this.lastUpdateTime = System.nanoTime();
    }

    @Override
    public void update(Player player, Map map) {
        if (!active || player == null) {
            return;
        }

        long currentTime = System.nanoTime();

        double deltaTime =
                (currentTime - lastUpdateTime) / 1_000_000_000.0;

        lastUpdateTime = currentTime;

        if (cooldownTimer > 0) {
            cooldownTimer = Math.max(0, cooldownTimer - deltaTime);
        }

        if (warning) {
            warningTimer -= deltaTime;

            if (warningTimer <= 0) {
                executeAttack(player);
            }

            return;
        }

        if (vulnerable) {
            updateVulnerability(deltaTime);
            return;
        }

        if (cooldownTimer <= 0 && !attacking) {
            startWarning(selectAttack(), player);
        }
    }

    @Override
    public AttackPattern selectAttack() {
        if (attacks.isEmpty()) {
            return null;
        }

        return attacks.get(random.nextInt(attacks.size()));
    }

    public void startWarning(AttackPattern pattern, Player player) {
        if (pattern == null || player == null) {
            return;
        }

        currentAttack = pattern;
        warning = true;
        warningTimer = warningDuration;

        currentAttack.warn(player);
    }

    public void executeAttack(Player player) {
        if (currentAttack == null || player == null) {
            return;
        }

        warning = false;
        attacking = true;

        currentAttack.execute(this, player);

        attacking = false;

        vulnerable = true;
        vulnerabilityTimer = vulnerableDuration;

        cooldownTimer = currentAttack.getCooldown();
    }

    public void updateVulnerability(double deltaTime) {
        if (!vulnerable) {
            return;
        }

        vulnerabilityTimer -= deltaTime;

        if (vulnerabilityTimer <= 0) {
            vulnerabilityTimer = 0;
            vulnerable = false;
        }
    }

    public int getPhaseTwoThreshold() {
        return phaseTwoThreshold;
    }

    public double getWarningDuration() {
        return warningDuration;
    }

    public double getVulnerableDuration() {
        return vulnerableDuration;
    }

    public AttackPattern getCurrentAttack() {
        return currentAttack;
    }

    public boolean isWarning() {
        return warning;
    }

    public boolean isAttacking() {
        return attacking;
    }
}
