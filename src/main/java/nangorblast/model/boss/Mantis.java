/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.boss;

import nangorblast.model.boss.attack.BossAttack;
import nangorblast.model.boss.attack.JumpSlam;
import nangorblast.model.boss.attack.ScytheSwipe;
import nangorblast.model.boss.attack.Spiderling;
import nangorblast.model.boss.attack.WallCrawl;
import nangorblast.util.Position;
/**
 * Boss White Glacier, rentan setelah Scythe Swipe atau Jump Slam (F05.3.5).
 */
public class Mantis extends Boss {
    public Mantis() {
        this(new Position(0, 0));
    }

    public Mantis(Position position) {
        super(position, DEFAULT_MAX_HEALTH, new BossAttack[]{
            new ScytheSwipe(),
            new JumpSlam(),
            new Spiderling(),
            new WallCrawl()
        });
    }

    public Mantis(Position position, BossAttack[] attacks) {
        super(position, DEFAULT_MAX_HEALTH, attacks);
    }

    public void phase2() {
        onEnterPhase2();
    }
}
