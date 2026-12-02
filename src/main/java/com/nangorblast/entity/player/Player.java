package com.nangorblast.entity.player;

import com.nangorblast.entity.Damageable;
import com.nangorblast.entity.Entity;
import com.nangorblast.entity.bomb.Bomb;
import com.nangorblast.entity.bomb.BombFactory;
import com.nangorblast.entity.bomb.BombManager;
import com.nangorblast.entity.bomb.BombType;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Atribut, pergerakan, bom, dan respawn untuk Player.
 * PIC: Obert Chandra (18225039)
 * Fitur: F01
 */
public class Player implements Entity, Damageable {
    public static final int INITIAL_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int MAX_BLAST_RANGE = 5;
    public static final double BASE_SPEED = 4.0;
    public static final double MAX_SPEED_MULTIPLIER = 2.0;
    public static final double INVULNERABLE_DURATION = 1.5;
    public static final double RESPAWN_DELAY = 0.5;

    private Position position;
    private Position spawnPosition;
    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double baseSpeed;
    private double speedMultiplier;
    private boolean invulnerable;
    private double invulnerableTimer;
    private boolean respawnPending;
    private double respawnTimer;
    private boolean remoteUnlocked;
    private BombType selectedBombType;
    private Position walkableBombPosition;

    public Player(Position spawnPosition) {
        this.spawnPosition = spawnPosition;
        this.position = spawnPosition;
        this.direction = Direction.DOWN;
        this.lives = INITIAL_LIVES;
        this.bombCapacity = 1;
        this.activeBombs = 0;
        this.blastRange = 1;
        this.baseSpeed = BASE_SPEED;
        this.speedMultiplier = 1.0;
        this.invulnerable = false;
        this.invulnerableTimer = 0.0;
        this.respawnPending = false;
        this.respawnTimer = 0.0;
        this.remoteUnlocked = false;
        this.selectedBombType = BombType.NORMAL;
        this.walkableBombPosition = null;
    }

    @Override
    public Position getPosition() {
        return position;
    }

    public Position getSpawnPosition() {
        return spawnPosition;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getLives() {
        return lives;
    }

    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getSpeed() {
        return baseSpeed * speedMultiplier;
    }

    public BombType getSelectedBombType() {
        return selectedBombType;
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public boolean isRespawnPending() {
        return respawnPending;
    }

    @Override
    public boolean isActive() {
        return isAlive() && !respawnPending;
    }

    @Override
    public boolean isAlive() {
        return lives > 0;
    }

    public boolean isDead() {
        return lives <= 0;
    }

    public void setDirection(Direction dir) {
        if (dir != null) {
            this.direction = dir;
        }
    }

    /**
     * Menggerakkan Player satu tile ke arah dir jika tidak terhalang tembok, bom, atau musuh.
     */
    public boolean move(Direction dir, Map map, List<Bomb> bombs, List<Enemy> enemies) {
        if (dir == null || !isAlive() || respawnPending || position == null) {
            return false;
        }
        this.direction = dir;
        Position target = position.move(dir);

        if (!canMoveTo(target, map) || isBlockedByBomb(target, bombs)) {
            return false;
        }

        if (hasEnemyAt(target, enemies)) {
            takeDamage(1);
            return false;
        }

        this.position = target;
        if (walkableBombPosition != null && !walkableBombPosition.equals(target)) {
            walkableBombPosition = null;
        }
        return true;
    }

    private boolean canMoveTo(Position target, Map map) {
        return map != null && map.isWalkable(target);
    }

    private boolean hasEnemyAt(Position target, List<Enemy> enemies) {
        if (target == null || enemies == null) {
            return false;
        }
        for (Enemy enemy : enemies) {
            if (enemy instanceof Entity entity && entity.isActive() && target.equals(entity.getPosition())) {
                return true;
            }
        }
        return false;
    }

    private boolean isBlockedByBomb(Position target, List<Bomb> bombs) {
        if (target == null || bombs == null) {
            return false;
        }
        for (Bomb bomb : bombs) {
            if (bomb != null && bomb.isActive() && target.equals(bomb.getPosition())) {
                if (walkableBombPosition != null && walkableBombPosition.equals(target)) {
                    continue;
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Meletakkan bom di posisi Player saat ini apabila kapasitas masih tersedia
     * dan tile belum ditempati bom aktif lain.
     */
    public Bomb placeBomb(BombManager bombManager) {
        if (!isAlive() || respawnPending || position == null || activeBombs >= bombCapacity) {
            return null;
        }
        if (bombManager != null) {
            for (Bomb existing : bombManager.getBombs()) {
                if (existing.isActive() && position.equals(existing.getPosition())) {
                    return null;
                }
            }
        }

        BombType typeToPlace = selectedBombType;
        if (typeToPlace == BombType.REMOTE && !remoteUnlocked) {
            typeToPlace = BombType.NORMAL;
        }

        Bomb bomb = BombFactory.createBomb(typeToPlace, position, this);
        activeBombs++;
        walkableBombPosition = position;

        if (bombManager != null) {
            bombManager.addBomb(bomb);
        }
        return bomb;
    }

    public boolean detonateRemoteBombs(BombManager bombManager, Map map) {
        if (!remoteUnlocked || bombManager == null) {
            return false;
        }
        return bombManager.detonateRemoteBombs(this, map);
    }

    public boolean detonateRemoteBombs(List<Bomb> bombs) {
        if (!remoteUnlocked || bombs == null) {
            return false;
        }
        boolean anyTriggered = false;
        for (Bomb bomb : bombs) {
            if (bomb != null && bomb.isActive() && bomb.getType() == BombType.REMOTE && bomb.getOwner() == this) {
                bomb.trigger();
                anyTriggered = true;
            }
        }
        return anyTriggered;
    }

    public void onBombExploded() {
        if (activeBombs > 0) {
            activeBombs--;
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0 || !isAlive() || invulnerable || respawnPending) {
            return;
        }
        lives = Math.max(0, lives - 1);
        if (lives > 0) {
            respawnPending = true;
            respawnTimer = RESPAWN_DELAY;
            invulnerable = true;
            invulnerableTimer = INVULNERABLE_DURATION;
        }
    }

    /**
     * Memindahkan kembali Player ke spawnPosition (atau tile aman kosong terdekat via BFS
     * apabila spawnPosition terhalang) setelah jeda respawn selesai.
     */
    public void respawn(Map map, List<Bomb> bombs, List<Enemy> enemies) {
        if (!isAlive()) {
            respawnPending = false;
            return;
        }

        Position safeTile = findNearestSafeTile(spawnPosition, map, bombs, enemies);
        if (safeTile != null) {
            this.position = safeTile;
        }
        this.direction = Direction.DOWN;
        this.walkableBombPosition = null;
        this.respawnPending = false;
        this.respawnTimer = 0.0;
        this.invulnerable = true;
        this.invulnerableTimer = INVULNERABLE_DURATION;
    }

    private Position findNearestSafeTile(Position origin, Map map, List<Bomb> bombs, List<Enemy> enemies) {
        if (origin == null || map == null || map.getGrid() == null) {
            return origin;
        }
        if (isTileSafeForRespawn(origin, map, bombs, enemies)) {
            return origin;
        }

        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.offer(origin);
        visited.add(origin);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (!map.getGrid().isValidPosition(next) || visited.contains(next)) {
                    continue;
                }
                if (isTileSafeForRespawn(next, map, bombs, enemies)) {
                    return next;
                }
                visited.add(next);
                queue.offer(next);
            }
        }
        return origin;
    }

    private boolean isTileSafeForRespawn(Position pos, Map map, List<Bomb> bombs, List<Enemy> enemies) {
        if (!map.isHazardFreeTile(pos)) {
            return false;
        }
        if (hasEnemyAt(pos, enemies)) {
            return false;
        }
        if (bombs != null) {
            for (Bomb bomb : bombs) {
                if (bomb != null && bomb.isActive() && pos.equals(bomb.getPosition())) {
                    return false;
                }
            }
        }
        return true;
    }

    public void update(double deltaTime) {
        double dt = Math.max(0.0, deltaTime);
        if (respawnPending) {
            respawnTimer -= dt;
            if (respawnTimer <= 0.0) {
                respawnTimer = 0.0;
                respawnPending = false;
            }
        }
        if (invulnerable) {
            invulnerableTimer -= dt;
            if (invulnerableTimer <= 0.0) {
                invulnerableTimer = 0.0;
                invulnerable = false;
            }
        }
    }

    public void update(double deltaTime, Map map, List<Bomb> bombs, List<Enemy> enemies) {
        double dt = Math.max(0.0, deltaTime);
        if (respawnPending) {
            respawnTimer -= dt;
            if (respawnTimer <= 0.0) {
                respawn(map, bombs, enemies);
                return;
            }
        }
        if (invulnerable) {
            invulnerableTimer -= dt;
            if (invulnerableTimer <= 0.0) {
                invulnerableTimer = 0.0;
                invulnerable = false;
            }
        }
    }

    public void reset() {
        this.position = spawnPosition;
        this.direction = Direction.DOWN;
        this.lives = INITIAL_LIVES;
        this.bombCapacity = 1;
        this.activeBombs = 0;
        this.blastRange = 1;
        this.speedMultiplier = 1.0;
        this.invulnerable = false;
        this.invulnerableTimer = 0.0;
        this.respawnPending = false;
        this.respawnTimer = 0.0;
        this.remoteUnlocked = false;
        this.selectedBombType = BombType.NORMAL;
        this.walkableBombPosition = null;
    }

    public void increaseBombCapacity() {
        if (bombCapacity < MAX_BOMB_CAPACITY) {
            bombCapacity++;
        }
    }

    public void increaseBlastRange() {
        if (blastRange < MAX_BLAST_RANGE) {
            blastRange++;
        }
    }

    public void increaseSpeed() {
        this.speedMultiplier = Math.min(MAX_SPEED_MULTIPLIER, this.speedMultiplier + 0.5);
    }

    public void unlockRemoteBomb() {
        this.remoteUnlocked = true;
    }

    public boolean selectBombType(BombType type) {
        if (type == null) {
            return false;
        }
        if (type == BombType.REMOTE && !remoteUnlocked) {
            return false;
        }
        this.selectedBombType = type;
        return true;
    }

    public void addLife() {
        if (lives < MAX_LIVES) {
            lives++;
        }
    }
}