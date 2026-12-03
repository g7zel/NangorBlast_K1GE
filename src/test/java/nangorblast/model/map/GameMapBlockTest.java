/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.config.MapData;
import nangorblast.config.MapLoader;
import nangorblast.model.bomb.BombType;
import nangorblast.util.Position;

/** Uji aturan F04 pada GameMap asli White Glacier. */
class GameMapBlockTest {

    private static final Path MAP = Path.of("config/maps/white_glacier.txt");

    private MapData data;
    private GameMap map;

    @BeforeEach
    void setUp() throws Exception {
        data = new MapLoader().load(MAP);
        map = GameMap.spawnFrom(data);
    }

    @Test
    void destructibleHancurDanTileMenjadiBisaDilalui() {
        Position position = data.positionsOf('D').get(0);

        assertTrue(map.destroyBlock(position, BombType.NORMAL));

        assertTrue(map.blockAt(position).isEmpty());
        assertTrue(map.isWalkable(position));
        assertFalse(map.destroyBlock(position, BombType.NORMAL));
    }

    @Test
    void indestructibleTidakHancurWalauKenaPumped() {
        Position position = data.positionsOf('#').get(0);

        assertFalse(map.destroyBlock(position, BombType.PUMPED));
        assertTrue(map.blockAt(position).isPresent());
        assertFalse(map.isWalkable(position));
    }
}
