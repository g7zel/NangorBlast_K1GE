/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.boss.attack;

import nangorblast.model.boss.Boss;
import nangorblast.model.map.GameMap;
import nangorblast.util.Position;

import java.util.ArrayList;
import java.util.List;
/**
 * Lompat dan hantam area 3x3 pada posisi player saat Warning.
 */
public class JumpSlam implements BossAttack {
    private Position lockedTarget;
    private final List<Position> lockedCells = new ArrayList<>();
    private long durationMs = 1000L;

    @Override
    public void warn(Boss boss, GameMap map, Position playerPos) {
        lockedCells.clear();
        boolean isPhase2 = boss != null && boss.getCurrentPhase() >= 2;
        durationMs = 1000L;
        if(boss == null || !boss.isActive()) {
            return;
        }
        lockedTarget = playerPos != null ? playerPos : boss.getPosition();
        if(lockedTarget == null) {
            return;
        }

        int radius = isPhase2 ? 2 : 1;
        for (int dr = -radius; dr <= radius; dr++) {
            for (int dc = -radius; dc <= radius; dc++) {
                Position cell = new Position(lockedTarget.row() + dr, lockedTarget.col() + dc);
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
        if (boss != null && lockedTarget != null && (map == null || map.isWalkable(lockedTarget))) {
            boss.setPosition(lockedTarget);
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

