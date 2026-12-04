/*
 * NIM  : 18223091
 * Nama : Jason Samuel
 */
package nangorblast.model.enemy;

import nangorblast.util.Direction;
import nangorblast.util.Position;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Normal Enemy tambahan hasil summon Mantis (F05.3.5).
 *
 * <p>Hatchling harus dikalahkan seperti enemy lain; tidak menghilang sendiri
 * agar syarat menang "seluruh enemy termasuk Hatchling" tetap berlaku.
 */
public class Hatchling extends Enemy {

    private static final double SPEED_SLOWDOWN = readSpeedSlowdown();

    private static double readSpeedSlowdown() {
        String raw = System.getProperty("nangor.hatchlingSpeedMultiplier");
        if (raw == null) {
            return 1.0;
        }
        try {
            return Math.min(4.0, Math.max(0.1, Double.parseDouble(raw)));
        } catch (NumberFormatException error) {
            return 1.0;
        }
    }

    private Position targetPosition;

    public Hatchling() {
        this(new Position(0, 0), 1.2, Direction.LEFT);
    }

    public Hatchling(Position position, double speed, Direction dir) {
        super(position, speed * 1.25 * SPEED_SLOWDOWN, dir, 0);
    }

    public void setTargetPosition(Position targetPosition) {
        this.targetPosition = targetPosition;
    }

    @Override
    public void update(long deltaMs) {
        if (!active || !stepIntervalElapsed(deltaMs)) {
            return;
        }

        if (targetPosition != null) {
            List<Direction> candidates = new ArrayList<>(List.of(Direction.values()));
            candidates.sort(Comparator.comparingInt(d -> {
                Position p = nextPositionIn(d);
                return Math.abs(p.row() - targetPosition.row())
                        + Math.abs(p.col() - targetPosition.col());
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
}
