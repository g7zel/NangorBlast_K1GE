/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.boss.attack;

import nangorblast.model.boss.Boss;
import nangorblast.model.map.GameMap;
import nangorblast.util.Direction;
import nangorblast.util.Position;

import java.util.ArrayList;
import java.util.List;
/**
 * Serangan 3 tile melebar di depan Mantis.
 */
public class ScytheSwipe implements BossAttack {
    private final List<Position> lockedCells = new ArrayList<>();
    private long durationMs = 1000L;

    @Override
    public void warn(Boss boss, GameMap map, Position playerPos) {
        lockedCells.clear();
        boolean isPhase2 = boss != null && boss.getCurrentPhase() >= 2;
        durationMs = isPhase2 ? 500L : 1000L;
        if(boss == null || !boss.isActive() || boss.getPosition() == null) {
            return;
        }

        Direction facing = boss.getDirection();
        Position origin = boss.getPosition();
        Direction perp = (facing == Direction.UP || facing == Direction.DOWN) ? Direction.LEFT : Direction.UP;
        int depth = isPhase2 ? 2 : 1;

        for(int d = 1; d<= depth; d++) {
            Position center = new Position(
                origin.row() + facing.dRow() * d,
                origin.col() + facing.dCol() * d
            );
            for (int side = -1; side <= 1; side++) {
                Position cell = new Position(
                    center.row() + perp.dRow() * side,
                    center.col() + perp.dCol() * side
                );
                if (map == null || map.isWalkable(cell)) {
                    lockedCells.add(cell);
                }
            }
        }
    }

    @Override
    public void execute(Boss boss, GameMap map, Position playerPos) {
        if(lockedCells.isEmpty()) {
            warn(boss, map, playerPos);
        }
    }

    @Override
    public List<Position> getActiveCells() {
        return List.copyOf(lockedCells);
    }

    @Override
    public boolean isVulnerableAfterExecute() {
        return true;
    }

    @Override
    public long getDurationMs() {
        return durationMs;
    }
}
