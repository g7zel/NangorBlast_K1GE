/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.enemy;

import nangorblast.util.Direction;
import nangorblast.util.Position;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
/**
 * Enemy dengan kondisi PATROL/CHASE, jarak deteksi 3 tile (F05.2).
 */
public class ChaseEnemy extends Enemy {
    public enum ChaseState {
        PATROL,
        CHASE
    }

    public static final int DETECTION_RADIUS_TILES = 3;

    private ChaseState state = ChaseState.PATROL;
    private Position targetPosition;
    private Position homePosition;

    public ChaseEnemy() {
        super();
        this.homePosition = this.position;
    }

    public ChaseEnemy(Position position, double speed, Direction dir) {
        super(position, speed, dir, 100);
        this.homePosition = position;
    }

    public void setTargetPosition(Position targetPosition) {
        this.targetPosition = targetPosition;
        updateState(); 
    }

    public ChaseState getState() {
        return state;
    }

    private void updateState() {
        if(targetPosition != null && this.position != null) {
            int distance = Math.abs(this.position.row() - targetPosition.row()) + Math.abs(this.position.col() - targetPosition.col());
            this.state = distance <= DETECTION_RADIUS_TILES ? ChaseState.CHASE : ChaseState.PATROL;
        } else {
            this.state = ChaseState.PATROL;
        }
    }

    @Override
    public void update(long deltaMs) {
        updateState();

        if(!stepIntervalElapsed(deltaMs)) {
            return;
        }
        Position goal = (state == ChaseState.CHASE && targetPosition != null) ? targetPosition : homePosition;
        
        if(goal != null && !this.position.equals(goal)) {
            List<Direction> candidates = new ArrayList<>(List.of(Direction.values()));
            candidates.sort(Comparator.comparingInt(d -> {
                Position p = nextPositionIn(d);
                return Math.abs(p.row() - goal.row()) + Math.abs(p.col() - goal.col());
            }));

            for(Direction candidateDir : candidates) {
                Position next = nextPositionIn(candidateDir);
                if(canMoveTo(next)) {
                    this.dir = candidateDir;
                    this.position = next;
                    return;
                }
            }
        }
        Position next = nextPositionIn(this.dir);
        if (canMoveTo(next)) {
            this.position = next;
        } else {
            this.dir = this.dir.opposite();
        }
    }
}
