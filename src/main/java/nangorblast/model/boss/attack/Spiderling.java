package nangorblast.model.boss.attack;

import nangorblast.model.boss.Boss;
import nangorblast.model.enemy.Hatchling;
import nangorblast.model.map.GameMap;
import nangorblast.util.Direction;
import nangorblast.util.Position;

import java.util.ArrayList;
import java.util.List;
/**
 * Memanggil 3 Hatchling.
 */
public class Spiderling implements BossAttack {
    private final List<Position> lockedSpawnSpots = new ArrayList<>();
    private final List<Hatchling> spawnedHatchlings = new ArrayList<>();
    private int desiredCount = 3;
    private long durationMs = 1000L;

    public void warn(Boss boss, GameMap map, Position playerPos) {
        lockedSpawnSpots.clear();
        boolean isPhase2 = boss != null && boss.getCurrentPhase() >= 2;
        desiredCount = isPhase2 ? 4 : 3;
        durationMs = 1000L;

        if (boss == null || !boss.isActive() || boss.getPosition() == null) {
            return;
        }
        Position origin = boss.getPosition();
        int[][] candidateOffsets = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
        };

        for (int[] off : candidateOffsets) {
            if (lockedSpawnSpots.size() >= desiredCount) {
                break;
            }
            Position spot = new Position(origin.row() + off[0], origin.col() + off[1]);
            if (map == null || map.isWalkable(spot)) {
                lockedSpawnSpots.add(spot);
            }
        }
    }

    @Override
    public void execute(Boss boss, GameMap map, Position playerPos) {
        spawnedHatchlings.clear();
        if (lockedSpawnSpots.isEmpty()) {
            warn(boss, map, playerPos);
        }
        for (Position spot : lockedSpawnSpots) {
            Hatchling h = new Hatchling(spot, 1.2, Direction.LEFT);
            h.setMap(map);
            h.setTargetPosition(playerPos);
            spawnedHatchlings.add(h);
            if (map != null) {
                map.addEnemy(h);
            }
        }
        lockedSpawnSpots.clear();
    }

    @Override
    public List<Position> getActiveCells() {
        return List.of();
    }

    @Override
    public boolean isVulnerableAfterExecute() {
        return false;
    }

    @Override
    public long getDurationMs() {
        return durationMs;
    }

    public List<Hatchling> getSpawnedHatchlings() {
        return List.copyOf(spawnedHatchlings);
    }
}

