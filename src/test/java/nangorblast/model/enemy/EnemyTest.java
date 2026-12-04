package nangorblast.model.enemy;

import nangorblast.util.Direction;
import nangorblast.util.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnemyTest {
    @Test
    void patrolEnemyMovesAndReversesAtBoundary() {
        PatrolEnemy patrol = new PatrolEnemy(new Position(2, 2), 2.5, Direction.RIGHT);

        patrol.update(500L);
        assertEquals(new Position(2, 3), patrol.getPosition());

        patrol.update(500L);
        assertEquals(new Position(2, 4), patrol.getPosition());
    }

    @Test
    void chaseEnemySwitchesBetweenPatrolAndChaseWithinThreeTiles() {
        ChaseEnemy chaser = new ChaseEnemy(new Position(5, 5), 2.5, Direction.LEFT);
        chaser.setTargetPosition(new Position(5, 1));
        assertEquals(ChaseEnemy.ChaseState.PATROL, chaser.getState());

        chaser.setTargetPosition(new Position(5, 2));
        assertEquals(ChaseEnemy.ChaseState.CHASE, chaser.getState());

        chaser.update(500L);
        assertEquals(new Position(5, 4), chaser.getPosition());
        assertEquals(Direction.LEFT, chaser.getDir());
    }

    @Test
    void enemyDeactivatesWhenHit() {
        Hatchling hatchling = new Hatchling(new Position(1, 1), 2.0, Direction.RIGHT);
        assertTrue(hatchling.isActive());

        hatchling.onHit();
        assertEquals(0, hatchling.getHealth());
        assertFalse(hatchling.isActive());
    }

    @Test
    void enemyDiamSelamaJedaAwal() {
        PatrolEnemy patrol = new PatrolEnemy(new Position(2, 2), 2.5, Direction.RIGHT);
        patrol.setStartDelayMs(4_000);

        patrol.update(4_000L);
        assertEquals(new Position(2, 2), patrol.getPosition());

        patrol.update(500L);
        assertEquals(new Position(2, 3), patrol.getPosition());
    }
}
