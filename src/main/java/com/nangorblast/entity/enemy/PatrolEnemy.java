
package com.nangorblast.entity.enemy;

import com.nangorblast.entity.player.Player;
import com.nangorblast.world.Map;
import com.nangorblast.world.grid.Direction;
import com.nangorblast.world.grid.Position;

import java.util.List;

public class PatrolEnemy extends Enemy {

    private List<Position> patrolPath;
    private int currentTarget;

    public PatrolEnemy(
            Position position,
            int health,
            double speed,
            List<Position> patrolPath
    ) {
        super(position, health, speed);

        this.patrolPath = patrolPath;
        this.currentTarget = 0;
    }

    @Override
    public void update(Player player, Map map) {
        if (!active || map == null ||
                patrolPath == null || patrolPath.isEmpty()) {
            return;
        }

        patrol();
        
        Position target = patrolPath.get(currentTarget);

        int rowDifference = target.row() - position.row();
        int colDifference = target.col() - position.col();

        Direction direction = null;

        if (rowDifference < 0) {
            direction = Direction.UP;
        } else if (rowDifference > 0) {
            direction = Direction.DOWN;
        } else if (colDifference < 0) {
            direction = Direction.LEFT;
        } else if (colDifference > 0) {
            direction = Direction.RIGHT;
        }

        if (direction != null) {
            move(direction, map);
        }
    }

    public void patrol() {
        if (patrolPath == null || patrolPath.isEmpty()) {
            return;
        }

        Position target = patrolPath.get(currentTarget);

        if (position.equals(target)) {
            currentTarget = (currentTarget + 1) % patrolPath.size();
        }
    }
}
