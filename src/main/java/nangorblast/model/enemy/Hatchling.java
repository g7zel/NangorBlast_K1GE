package nangorblast.model.enemy;

import nangorblast.util.Direction;
import nangorblast.util.Position;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
/**
 * Normal Enemy tambahan hasil summon Mantis (F05.3.5).
 */
public class Hatchling extends Enemy {
private long lifetimeMs;
    private Position targetPosition;

    public Hatchling() {
        this(new Position(0, 0), 1.2, Direction.LEFT, 15000L);
    }

    public Hatchling(Position position, double speed, Direction dir) {
        this(position, speed, dir, 15000L);
    }

    public Hatchling(Position position, double speed, Direction dir, long lifetimeMs) {
        super(position, speed * 1.25, dir, 0);
        this.lifetimeMs = Math.max(1000L, lifetimeMs);
    }

    public void setTargetPosition(Position targetPosition) {
        this.targetPosition = targetPosition;
    }

    @Override
    public void update(long deltaMs) {
        if (!active) {
            return;
        }
        if (deltaMs > 0L) {
            lifetimeMs -= deltaMs;
            if (lifetimeMs <= 0L) {
                this.active = false;
                return;
            }
        }
        if (!stepIntervalElapsed(deltaMs)) {
            return;
        }

        if (targetPosition != null) {
            List<Direction> candidates = new ArrayList<>(List.of(Direction.values()));
            candidates.sort(Comparator.comparingInt(d -> {
                Position p = nextPositionIn(d);
                return Math.abs(p.row() - targetPosition.row()) + Math.abs(p.col() - targetPosition.col());
            }));
            for (Direction candidateDir : candidates) {
                Position next = nextPositionIn(candidateDir);
                if (canMoveTo(next)) {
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

    public long getLifetimeMs() {
        return lifetimeMs;
    }
}
