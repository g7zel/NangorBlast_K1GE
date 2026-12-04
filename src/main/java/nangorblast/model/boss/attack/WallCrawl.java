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
 * Berpindah cepat menyusuri dinding arena tanpa damage.
 */
public class WallCrawl implements BossAttack {
    private Position lockedDestination;
    private Position lockedPlayerPos;
    private final List<Position> followUpSwipeCells = new ArrayList<>();
    private boolean isPhase2AtStart = false;
    private long durationMs = 1000L;

    @Override
    public void warn(Boss boss, GameMap map, Position playerPos) {
        followUpSwipeCells.clear();
        lockedPlayerPos = playerPos;
        isPhase2AtStart = boss != null && boss.getCurrentPhase() >= 2;
        durationMs = 1000L;

        if(boss == null || !boss.isActive() || boss.getPosition() == null) {
            lockedDestination = null;
            return;
        }
        Direction dir = boss.getDirection();
        Position current = boss.getPosition();
        Position step2 = new Position(current.row() + dir.dRow() * 2, current.col() + dir.dCol() * 2);
        Position step1 = current.translate(dir);

        if (map == null || map.isWalkable(step2)) {
            lockedDestination = step2;
        } else if (map.isWalkable(step1)) {
            lockedDestination = step1;
        } else {
            Direction opp = dir.opposite();
            boss.setDirection(opp);
            Position back = current.translate(opp);
            lockedDestination = (map.isWalkable(back)) ? back : current;
        }

        if (isPhase2AtStart && lockedPlayerPos != null) {
            int dRow = lockedPlayerPos.row() - lockedDestination.row();
            int dCol = lockedPlayerPos.col() - lockedDestination.col();
            Direction swipeDir;
            if (Math.abs(dRow) >= Math.abs(dCol)) {
                swipeDir = dRow >= 0 ? Direction.DOWN : Direction.UP;
            } else {
                swipeDir = dCol >= 0 ? Direction.RIGHT : Direction.LEFT;
            }
            boss.setDirection(swipeDir);
            Position front = lockedDestination.translate(swipeDir);
            Direction perp = (swipeDir == Direction.UP || swipeDir == Direction.DOWN) ? Direction.LEFT : Direction.UP;
            for (int side = -1; side <= 1; side++) {
                Position c = new Position(front.row() + perp.dRow() * side, front.col() + perp.dCol() * side);
                if (map == null || map.isWalkable(c)) {
                    followUpSwipeCells.add(c);
                }
            }
        }
    }

    @Override
    public void execute(Boss boss, GameMap map, Position playerPos) {
        if(lockedDestination == null) {
            warn(boss, map, playerPos);
        }
        if (boss != null && lockedDestination != null && (map == null || map.isWalkable(lockedDestination))) {
            boss.setPosition(lockedDestination);
        }
    }

    @Override
    public List<Position> getActiveCells() {
        return List.copyOf(followUpSwipeCells);
    }

    @Override
    public boolean isVulnerableAfterExecute() {
        return false;
    }

    @Override
    public long getDurationMs() {
        return durationMs;
    }

    public Position getLockedDestination() {
        return lockedDestination;
    }
}
