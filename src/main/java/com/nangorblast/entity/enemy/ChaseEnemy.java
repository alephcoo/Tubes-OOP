package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Map;
import com.nangorblast.world.Position;

import java.util.ArrayList;
import java.util.List;

public class ChaseEnemy extends Enemy {
    public static final int DEFAULT_DETECTION_RANGE = 3;

    private final int detectionRange = DEFAULT_DETECTION_RANGE;
    private final List<Position> patrolPath;
    private int currentTarget;
    private EnemyState state;

    public ChaseEnemy(Position position, int health, double speed) {
        this(position, health, speed, List.of(position));
    }

    public ChaseEnemy(Position position, int health, double speed, List<Position> patrolPath) {
        super(position, health, speed);
        this.patrolPath = (patrolPath == null || patrolPath.isEmpty())
                ? new ArrayList<>(List.of(position))
                : new ArrayList<>(patrolPath);
        this.currentTarget = 0;
        this.state = EnemyState.PATROL;
    }

    @Override
    public void update(Player player, Map map) {
        if (!active || player == null || map == null) {
            return;
        }

        if (detectPlayer(player)) {
            state = EnemyState.CHASE;
            chasePlayer(player, map);
        } else {
            state = EnemyState.PATROL;
            patrolOrReturn(map);
        }
    }

    public boolean detectPlayer(Player player) {
        if (player == null || player.getPosition() == null || position == null) {
            return false;
        }

        Position playerPosition = player.getPosition();
        int distance = Math.abs(position.row() - playerPosition.row())
                + Math.abs(position.col() - playerPosition.col());

        return distance <= detectionRange;
    }

    public void chasePlayer(Player player, Map map) {
        if (player == null || map == null || player.getPosition() == null) {
            return;
        }
        stepToward(player.getPosition(), map);
    }

    private void patrolOrReturn(Map map) {
        if (patrolPath.isEmpty()) {
            return;
        }

        Position target = patrolPath.get(currentTarget);
        if (position.equals(target)) {
            if (patrolPath.size() == 1) {
                return;
            }
            currentTarget = (currentTarget + 1) % patrolPath.size();
            target = patrolPath.get(currentTarget);
        }

        stepToward(target, map);
    }

    private void stepToward(Position target, Map map) {
        if (target == null || position == null || position.equals(target)) {
            return;
        }

        int rowDifference = target.row() - position.row();
        int colDifference = target.col() - position.col();

        Direction firstDirection = null;
        Direction secondDirection = null;

        if (Math.abs(rowDifference) >= Math.abs(colDifference)) {
            if (rowDifference != 0) {
                firstDirection = rowDifference < 0 ? Direction.UP : Direction.DOWN;
            }
            if (colDifference != 0) {
                secondDirection = colDifference < 0 ? Direction.LEFT : Direction.RIGHT;
            }
        } else {
            if (colDifference != 0) {
                firstDirection = colDifference < 0 ? Direction.LEFT : Direction.RIGHT;
            }
            if (rowDifference != 0) {
                secondDirection = rowDifference < 0 ? Direction.UP : Direction.DOWN;
            }
        }

        if (firstDirection != null && map.isWalkable(position.move(firstDirection))) {
            move(firstDirection, map);
            return;
        }

        if (secondDirection != null && map.isWalkable(position.move(secondDirection))) {
            move(secondDirection, map);
        }
    }

    public EnemyState getState() {
        return state;
    }

    public List<Position> getPatrolPath() {
        return List.copyOf(patrolPath);
    }
}
