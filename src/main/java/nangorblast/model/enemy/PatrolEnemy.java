/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.enemy;

import nangorblast.util.Direction;
import nangorblast.util.Position;
/**
 * Enemy yang selalu mengikuti jalur patrol (F05.2).
 */
public class PatrolEnemy extends Enemy {
    public PatrolEnemy() {
        super();
    }

    public PatrolEnemy(Position position, double speed, Direction dir) {
        super(position, speed, dir, 100);
    }

    @Override
    public void update(long deltaMs) {
        if(!stepIntervalElapsed(deltaMs)) {
            return;
        }
        Position next = nextPositionIn(this.dir);
        if(canMoveTo(next)) {
            this.position = next;
            return;
        }
        Direction opposite = this.dir.opposite();
        Position reversed = nextPositionIn(opposite);
        if (canMoveTo(reversed)) {
            this.dir = opposite;
            this.position = reversed;
            return;
        }

        for (Direction fallback : Direction.values()) {
            if (fallback != this.dir && fallback != opposite) {
                Position alt = nextPositionIn(fallback);
                if(canMoveTo(alt)) {
                    this.dir = fallback;
                    this.position = alt;
                    return;
                }
            }
        }
    }
}
