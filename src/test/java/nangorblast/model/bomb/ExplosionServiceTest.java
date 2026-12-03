/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.model.block.Block;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.block.IndestructibleBlock;
import nangorblast.model.block.ReinforcedBlock;
import nangorblast.model.entity.Player;
import nangorblast.util.Position;

class ExplosionServiceTest {

    private static final Position CENTER = new Position(3, 3);

    private final Player player = new Player(CENTER);
    private final FakeExplosionField field = new FakeExplosionField(7);
    private final ExplosionService service = new ExplosionService(field);

    @Test
    void menyebarKeEmpatArahSejauhBlastRange() {
        Explosion explosion = service.explode(new NormalBomb(CENTER, player, 2));

        assertEquals(9, explosion.getAffected().size());
        assertTrue(explosion.hits(CENTER));
        assertTrue(explosion.hits(new Position(3, 1)));
        assertTrue(explosion.hits(new Position(3, 5)));
        assertTrue(explosion.hits(new Position(1, 3)));
        assertTrue(explosion.hits(new Position(5, 3)));
    }

    @Test
    void indestructibleMenghentikanLedakanDanTidakMasukArea() {
        Block wall = new IndestructibleBlock(new Position(3, 5));
        field.put(wall);

        Explosion explosion = service.explode(new NormalBomb(CENTER, player, 3));

        assertTrue(explosion.hits(new Position(3, 4)));
        assertFalse(explosion.hits(new Position(3, 5)));
        assertFalse(explosion.hits(new Position(3, 6)));
        assertTrue(wall.isActive());
    }

    @Test
    void destructibleHancurDanTileBlockTidakMasukArea() {
        Block block = new DestructibleBlock(new Position(3, 4));
        field.put(block);

        Explosion explosion = service.explode(new NormalBomb(CENTER, player, 3));

        assertTrue(explosion.hits(new Position(3, 3)));
        assertFalse(explosion.hits(new Position(3, 4)));
        assertFalse(explosion.hits(new Position(3, 5)));
        assertFalse(block.isActive());
        assertTrue(field.blockAt(new Position(3, 4)).isEmpty());
    }

    @Test
    void reinforcedHanyaHancurOlehPumpedBomb() {
        Block byNormal = new ReinforcedBlock(new Position(3, 4));
        field.put(byNormal);

        service.explode(new NormalBomb(CENTER, player, 2));
        assertTrue(byNormal.isActive());

        FakeExplosionField pumpedField = new FakeExplosionField(7);
        Block byPumped = new ReinforcedBlock(new Position(3, 4));
        pumpedField.put(byPumped);

        new ExplosionService(pumpedField).explode(new PumpedBomb(CENTER, player, 1));
        assertFalse(byPumped.isActive());
    }

    @Test
    void bombLainDiAreaLangsungTerpicu() {
        Bomb source = new NormalBomb(CENTER, player, 2);
        Bomb chained = new NormalBomb(new Position(3, 4), player, 2);
        field.addBomb(source);
        field.addBomb(chained);

        service.explode(source);

        assertTrue(chained.hasExploded());
    }

    @Test
    void batasMapMenghentikanLedakan() {
        Explosion explosion = service.explode(
                new NormalBomb(new Position(0, 0), player, 5));

        assertEquals(11, explosion.getAffected().size());
        assertFalse(explosion.hits(new Position(-1, 0)));
    }

    /** Map palsu tanpa aturan F00/F07. */
    private static final class FakeExplosionField implements ExplosionField {
        private final int size;
        private final Map<Position, Block> blocks = new LinkedHashMap<>();
        private final List<Bomb> bombs = new ArrayList<>();

        FakeExplosionField(int size) {
            this.size = size;
        }

        void put(Block block) {
            blocks.put(block.getPosition(), block);
        }

        void addBomb(Bomb bomb) {
            bombs.add(bomb);
        }

        @Override
        public boolean contains(Position position) {
            return position.row() >= 0 && position.row() < size
                    && position.col() >= 0 && position.col() < size;
        }

        @Override
        public Optional<Block> blockAt(Position position) {
            return Optional.ofNullable(blocks.get(position));
        }

        @Override
        public boolean destroyBlock(Position position, BombType bombType) {
            Block block = blocks.get(position);
            if (block == null || !block.onHit(bombType)) {
                return false;
            }
            blocks.remove(position);
            return true;
        }

        @Override
        public void addExplosion(Explosion explosion, Set<Position> affected) {
            // Tidak perlu disimpan untuk pengujian area.
        }

        @Override
        public List<Bomb> getBombs() {
            return List.copyOf(bombs);
        }
    }
}
