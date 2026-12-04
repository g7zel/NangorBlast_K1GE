/*
 * NIM  :
 * Nama :
 */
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

    /** Batas Hatchling aktif agar tidak menumpuk di map kecil. Default 4 (satu batch fase 2). */
    private static final int MAX_ACTIVE = readMaxActive();

    private static int readMaxActive() {
        String raw = System.getProperty("nangor.maxHatchlings");
        if (raw == null) {
            return 4;
        }
        try {
            return Math.min(20, Math.max(0, Integer.parseInt(raw.trim())));
        } catch (NumberFormatException error) {
            return 4;
        }
    }
    private long durationMs = 1000L;
    /** Tuning tim: Hatchling mengalikan 1.25, hasilnya 0.4 (satu tile tiap 1250 ms). */
    private static final double HATCHLING_BASE_SPEED = 0.32;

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
        int active = map == null ? 0 : (int) map.getEnemies().stream()
                .filter(enemy -> enemy instanceof Hatchling && enemy.isActive())
                .count();
        int allowed = Math.max(0, MAX_ACTIVE - active);
        int spawned = 0;
        for (Position spot : lockedSpawnSpots) {
            if (spawned >= allowed) {
                break;
            }
            Hatchling h = new Hatchling(spot, HATCHLING_BASE_SPEED, Direction.LEFT);
            h.setMap(map);
            h.setTargetPosition(playerPos);
            if (map == null || map.addEnemy(h)) {
                spawnedHatchlings.add(h);
                spawned++;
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

