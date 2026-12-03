/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.BombType;
import nangorblast.util.Position;

class BlockTest {

    private static final Position POSITION = new Position(2, 3);

    @Test
    void indestructibleTetapBertahanDariSemuaJenisBomb() {
        Block block = new IndestructibleBlock(POSITION);

        assertFalse(block.onHit(BombType.NORMAL));
        assertFalse(block.onHit(BombType.PUMPED));
        assertFalse(block.onHit(BombType.REMOTE));
        assertTrue(block.isActive());
    }

    @Test
    void destructibleHancurOlehSemuaJenisBomb() {
        for (BombType type : BombType.values()) {
            Block block = new DestructibleBlock(POSITION);

            assertTrue(block.onHit(type), "Destructible harus hancur oleh " + type);
            assertFalse(block.isActive());
        }
    }

    @Test
    void reinforcedHanyaHancurOlehPumpedBomb() {
        Block byNormal = new ReinforcedBlock(POSITION);
        Block byRemote = new ReinforcedBlock(POSITION);
        Block byPumped = new ReinforcedBlock(POSITION);

        assertFalse(byNormal.onHit(BombType.NORMAL));
        assertFalse(byRemote.onHit(BombType.REMOTE));
        assertTrue(byPumped.onHit(BombType.PUMPED));
        assertTrue(byNormal.isActive());
        assertTrue(byRemote.isActive());
        assertFalse(byPumped.isActive());
    }

    @Test
    void blockYangSudahHancurTidakHancurDuaKali() {
        Block block = new DestructibleBlock(POSITION);

        assertTrue(block.onHit(BombType.NORMAL));
        assertFalse(block.onHit(BombType.PUMPED));
    }
}
