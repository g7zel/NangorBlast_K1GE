/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast.score;

import static org.junit.jupiter.api.Assertions.assertEquals;

import nangorblast.core.EventBus;
import nangorblast.core.GameEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScoreManagerTest {
    private ScoreManager score;

    @BeforeEach
    void setUp() {
        score = new ScoreManager();
    }

    @Test
    void startsAtZero() {
        assertEquals(0, score.getScore());
    }

    @Test
    void normalEnemyGives100() {
        score.onEvent(GameEvent.ENEMY_KILLED);
        assertEquals(100, score.getScore());
    }

    @Test
    void bossGives500() {
        score.onEvent(GameEvent.BOSS_KILLED);
        assertEquals(500, score.getScore());
    }

    @Test
    void otherEventsDoNotChangeScore() {
        score.onEvent(GameEvent.PLAYER_HIT);
        score.onEvent(GameEvent.BLOCK_DESTROYED);
        score.onEvent(GameEvent.POWERUP_COLLECTED);
        score.onEvent(GameEvent.PLAYER_REACHED_EXIT);
        assertEquals(0, score.getScore());
    }

    @Test
    void winBonusAddsLivesAndSecondsOnce() {
        score.onEvent(GameEvent.ENEMY_KILLED);
        score.finalizeWin(3, 120);
        assertEquals(100 + 3 * 100 + 120 * 10, score.getScore());
        score.finalizeWin(3, 120);
        assertEquals(100 + 3 * 100 + 120 * 10, score.getScore());
    }

    @Test
    void winBonusIgnoresNegativeValues() {
        score.finalizeWin(-1, -5);
        assertEquals(0, score.getScore());
    }

    @Test
    void resetReturnsToZeroAndAllowsNewWinBonus() {
        score.onEvent(GameEvent.BOSS_KILLED);
        score.finalizeWin(1, 1);
        score.reset();
        assertEquals(0, score.getScore());
        score.finalizeWin(1, 1);
        assertEquals(110, score.getScore());
    }

    @Test
    void worksAsSubscriberOnEventBus() {
        EventBus<GameEvent> bus = new EventBus<>();
        bus.subscribe(score);
        bus.publish(GameEvent.ENEMY_KILLED);
        bus.publish(GameEvent.ENEMY_KILLED);
        bus.publish(GameEvent.BOSS_KILLED);
        assertEquals(700, score.getScore());
    }
}
