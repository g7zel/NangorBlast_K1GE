/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.bomb;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Player;
import nangorblast.util.Position;

class ExplosionTest {

    private static final Position CENTER = new Position(2, 2);

    private static Explosion explosion() {
        return new Explosion(CENTER, 1, new Player(CENTER),
                Set.of(CENTER, new Position(2, 3)));
    }

    @Test
    void ledakanBerlangsungLimaRatusMilidetik() {
        Explosion explosion = explosion();

        explosion.update(499);
        assertTrue(explosion.isActive());

        explosion.update(1);
        assertFalse(explosion.isActive());
    }

    @Test
    void hitsHanyaUntukTileDiArea() {
        Explosion explosion = explosion();

        assertTrue(explosion.hits(CENTER));
        assertTrue(explosion.hits(new Position(2, 3)));
        assertFalse(explosion.hits(new Position(4, 4)));
    }
}
