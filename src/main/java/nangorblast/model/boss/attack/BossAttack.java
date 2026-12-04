/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.boss.attack;

import nangorblast.model.boss.Boss;
import nangorblast.model.map.GameMap;
import nangorblast.util.Position;

import java.util.List;
/**
 * Strategi serangan boss (Strategy pattern).
 */
public interface BossAttack {
    void warn(Boss boss, GameMap map, Position playerPos);
    
    void execute(Boss boss, GameMap map, Position playerPos);
    
    List<Position> getActiveCells();

    boolean isVulnerableAfterExecute();
    
    long getDurationMs();
}
