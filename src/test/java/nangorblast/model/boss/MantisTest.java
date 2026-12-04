package nangorblast.model.boss;

import nangorblast.model.boss.attack.BossAttack;
import nangorblast.model.boss.attack.ScytheSwipe;
import nangorblast.util.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MantisTest {
    @Test
    void mantisEntersPhase2AtHalfHealthAndDiesAfterEightHits() {
        Mantis mantis = new Mantis(new Position(4, 4));
        assertEquals(8, mantis.getMaxHealth());
        assertEquals(8, mantis.getHealth());
        assertEquals(1, mantis.getCurrentPhase());

        for (int i = 0; i < 4; i++) {
            mantis.takeHit();
        }
        assertEquals(4, mantis.getHealth());
        assertEquals(2, mantis.getCurrentPhase());

        for (int i = 0; i < 4; i++) {
            mantis.takeHit();
        }
        assertEquals(0, mantis.getHealth());
        assertFalse(mantis.isActive());
    }

    @Test
    void mantisWarnsExecutesAndBecomesVulnerableAfterScytheSwipe() {
        Mantis mantis = new Mantis(new Position(4, 4), new BossAttack[]{new ScytheSwipe()});
        mantis.setPlayerPosition(new Position(4, 2));

        mantis.update(5000L);
        assertTrue(mantis.isWarningActive());

        mantis.update(1000L);
        assertFalse(mantis.isWarningActive());
        assertTrue(mantis.isAttackActive());

        mantis.update(1000L);
        assertFalse(mantis.isAttackActive());
        assertTrue(mantis.isVulnerable());

        mantis.update(4000L);
        assertFalse(mantis.isVulnerable());
    }

    @Test
    void mantisHanyaMenyerangSaatPlayerDalamJangkauan() {
        Mantis mantis = new Mantis(new Position(4, 4), new BossAttack[]{new ScytheSwipe()});
        mantis.setAttackRange(5);

        mantis.setPlayerPosition(new Position(4, 10));
        mantis.update(5000L);
        assertFalse(mantis.isWarningActive());

        mantis.setPlayerPosition(new Position(4, 9));
        mantis.update(50L);
        assertTrue(mantis.isWarningActive());
    }
}
