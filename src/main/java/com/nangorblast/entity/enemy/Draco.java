package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Draco extends BossEnemy {

    private final int phaseTwoThreshold = 4;
    private final double warningDuration = 1.0;
    private final double vulnerableDuration = 4.0;

    private double warningTimer;
    private double attackTimer;
    private double vulnerabilityTimer;
    private double cooldownTimer;

    private AttackPattern currentAttack;
    private AttackPattern lastAttack;
    private Position lockedTarget;
    private Set<Position> lockedAttackTiles = new LinkedHashSet<>();

    private boolean warning;
    private boolean attacking;
    private boolean attackHitPlayer;
    private boolean swoopMoved;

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
        this.attackTimer = 0;
        this.vulnerabilityTimer = 0;
        this.cooldownTimer = 0;

        this.warning = false;
        this.attacking = false;
        this.attackHitPlayer = false;
        this.swoopMoved = false;

        this.lastUpdateTime = System.nanoTime();
    }

    @Override
    public void update(Player player, Map map) {
        if (!active || player == null) {
            return;
        }

        long currentTime = System.nanoTime();
        double deltaTime = Math.max(0.0, (currentTime - lastUpdateTime) / 1_000_000_000.0);
        lastUpdateTime = currentTime;

        step(deltaTime, player, map);
    }

    /**
     * Memajukan siklus state Draco secara deterministik sebesar deltaTime detik.
     */
    public void step(double deltaTime, Player player, Map map) {
        if (!active || player == null) {
            return;
        }
        double dt = Math.max(0.0, deltaTime);

        if (warning) {
            warningTimer -= dt;
            if (warningTimer <= 0.0) {
                beginAttackExecution(player, map);
            }
            return;
        }

        if (attacking) {
            applyActiveAttackTick(player, map);
            attackTimer -= dt;
            if (attackTimer <= 0.0) {
                finishAttackExecution();
            }
            return;
        }

        if (vulnerable) {
            updateVulnerability(dt);
        }

        if (cooldownTimer > 0.0) {
            cooldownTimer = Math.max(0.0, cooldownTimer - dt);
            attackCooldown = cooldownTimer;
            if (cooldownTimer > 0.0) {
                return;
            }
        }

        AttackPattern chosen = selectAttack(player, map);
        if (chosen != null) {
            startWarning(chosen, player, map);
        }
    }

    @Override
    public AttackPattern selectAttack() {
        return selectAttack(null, null);
    }

    public AttackPattern selectAttack(Player player, Map map) {
        if (attacks.isEmpty()) {
            return null;
        }

        List<AttackPattern> usable = new ArrayList<>();
        for (AttackPattern candidate : attacks) {
            if (player == null || candidate.canUse(this, player, map)) {
                usable.add(candidate);
            }
        }
        if (usable.isEmpty()) {
            usable.addAll(attacks);
        }

        // F05.3.1 poin 3: serangan sama tidak dipilih 2 kali berturut-turut bila masih ada opsi lain
        if (lastAttack != null && usable.size() > 1) {
            List<AttackPattern> nonRepeating = new ArrayList<>();
            for (AttackPattern candidate : usable) {
                if (candidate != lastAttack && !candidate.getClass().equals(lastAttack.getClass())) {
                    nonRepeating.add(candidate);
                }
            }
            if (!nonRepeating.isEmpty()) {
                usable = nonRepeating;
            }
        }

        return usable.get(random.nextInt(usable.size()));
    }

    public void startWarning(AttackPattern pattern, Player player) {
        startWarning(pattern, player, null);
    }

    public void startWarning(AttackPattern pattern, Player player, Map map) {
        if (pattern == null || player == null) {
            return;
        }

        this.currentAttack = pattern;
        this.warning = true;
        this.attacking = false;
        this.warningTimer = warningDuration;
        this.attackHitPlayer = false;
        this.swoopMoved = false;

        // Kunci arah dan posisi target saat Warning dimulai (F05.3.1 poin 5)
        this.lockedTarget = player.getPosition();
        this.direction = directionToward(this.position, this.lockedTarget);
        this.lockedAttackTiles = (map != null)
                ? new LinkedHashSet<>(pattern.computeTargetTiles(this, this.direction, this.lockedTarget, map))
                : new LinkedHashSet<>();

        currentAttack.warn(player);
    }

    private void beginAttackExecution(Player player, Map map) {
        if (currentAttack == null || player == null) {
            warning = false;
            return;
        }
        warning = false;
        attacking = true;
        attackTimer = currentAttack.getDuration(phase);
        attackHitPlayer = false;
        swoopMoved = false;

        applyActiveAttackTick(player, map);
    }

    private void applyActiveAttackTick(Player player, Map map) {
        if (currentAttack == null || player == null) {
            return;
        }

        if (currentAttack instanceof Swoop swoop && !swoopMoved) {
            swoop.execute(this, player, map, lockedAttackTiles, lockedTarget);
            swoopMoved = true;
            if (player.isActive() && lockedAttackTiles.contains(player.getPosition())) {
                attackHitPlayer = true;
            }
            return;
        }

        if (!attackHitPlayer && player.isActive() && lockedAttackTiles.contains(player.getPosition())) {
            player.takeDamage(1);
            attackHitPlayer = true;
        }
    }

    private void finishAttackExecution() {
        attacking = false;
        attackTimer = 0.0;
        lockedAttackTiles.clear();

        if (currentAttack != null) {
            lastAttack = currentAttack;
            cooldownTimer = currentAttack.getCooldown();
            attackCooldown = cooldownTimer;

            // F05.3.2: Draco hanya rentan 4 detik pertama dari cooldown setelah Fire Breath & Swoop
            if (currentAttack.grantsVulnerability()) {
                vulnerable = true;
                vulnerabilityTimer = vulnerableDuration;
            } else {
                vulnerable = false;
                vulnerabilityTimer = 0.0;
            }
        }
    }

    public void executeAttack(Player player) {
        beginAttackExecution(player, null);
        finishAttackExecution();
    }

    public void updateVulnerability(double deltaTime) {
        if (!vulnerable) {
            return;
        }

        vulnerabilityTimer -= Math.max(0.0, deltaTime);

        if (vulnerabilityTimer <= 0) {
            vulnerabilityTimer = 0;
            vulnerable = false;
        }
    }

    public static Direction directionToward(Position from, Position to) {
        if (from == null || to == null) {
            return Direction.LEFT;
        }
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        if (Math.abs(dr) >= Math.abs(dc)) {
            return dr < 0 ? Direction.UP : Direction.DOWN;
        }
        return dc < 0 ? Direction.LEFT : Direction.RIGHT;
    }

    /**
     * Mengembalikan tile yang sedang diberi peringatan (!) atau sedang terkena serangan aktif Draco.
     */
    public Set<Position> getActiveWarningTiles() {
        if (!active || (!warning && !attacking)) {
            return Set.of();
        }
        return Collections.unmodifiableSet(lockedAttackTiles);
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

    public AttackPattern getLastAttack() {
        return lastAttack;
    }

    public boolean isWarning() {
        return warning;
    }

    public boolean isAttacking() {
        return attacking;
    }
}
