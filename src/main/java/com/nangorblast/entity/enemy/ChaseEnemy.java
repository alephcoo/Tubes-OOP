
package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import com.nangorblast.world.grid.Direction;
import com.nangorblast.world.grid.Position;

public class ChaseEnemy extends Enemy {

    private int detectionRange = 3;
    private EnemyState state;

    public ChaseEnemy(Position position, int health, double speed) {
        super(position, health, speed);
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
        }
    }

    public boolean detectPlayer(Player player) {
        if (player == null) {
            return false;
        }

        Position playerPosition = player.getPosition();

        int distance =
                Math.abs(position.row() - playerPosition.row())
                + Math.abs(position.col() - playerPosition.col());

        return distance <= detectionRange;
    }

    public void chasePlayer(Player player, Map map) {
        if (player == null || map == null) {
            return;
        }

        Position target = player.getPosition();

        int rowDifference = target.row() - position.row();
        int colDifference = target.col() - position.col();

        Direction firstDirection;
        Direction secondDirection;

        if (Math.abs(rowDifference) >= Math.abs(colDifference)) {
            firstDirection = rowDifference < 0
                    ? Direction.UP : Direction.DOWN;

            secondDirection = colDifference < 0
                    ? Direction.LEFT : Direction.RIGHT;
        } else {
            firstDirection = colDifference < 0
                    ? Direction.LEFT : Direction.RIGHT;

            secondDirection = rowDifference < 0
                    ? Direction.UP : Direction.DOWN;
        }

        Position nextPosition = position.move(firstDirection);

        if (map.isWalkable(nextPosition)) {
            move(firstDirection, map);
            return;
        }

        nextPosition = position.move(secondDirection);

        if (map.isWalkable(nextPosition)) {
            move(secondDirection, map);
        }
    }

    public EnemyState getState() {
        return state;
    }
}
