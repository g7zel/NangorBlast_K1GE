/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.config.MapData;
import nangorblast.model.entity.Player;
import nangorblast.model.map.GameMap;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.util.Position;

/** Uji sambungan ledakan ke GameMap asli (F03 + F04 + F07). */
class GameMapExplosionTest {

    private static final List<String> ROWS = List.of(
            "#######",
            "#P..D.#",
            "#....B#",
            "#.....#",
            "#######");

    private GameMap map;
    private Player player;
    private BombManager bombManager;
    private ExplosionService explosionService;
    private final List<Explosion> explosions = new ArrayList<>();

    @BeforeEach
    void setUp() {
        map = GameMap.spawnFrom(new MapData(ROWS));
        player = map.getPlayer();
        bombManager = new BombManager(map);
        explosionService = new ExplosionService(map);
        bombManager.addExplosionObserver(bomb -> explosions.add(explosionService.explode(bomb)));
    }

    @Test
    void ledakanMenghancurkanDestructibleDanBerhentiDiTilenya() {
        player.applyPowerUp(PowerUpType.FIRE_UP);
        player.applyPowerUp(PowerUpType.FIRE_UP);
        bombManager.placeBomb(player);

        map.getBombs().get(0).update(3_000);

        assertEquals(1, explosions.size());
        Explosion explosion = explosions.get(0);
        assertTrue(map.getExplosions().contains(explosion));
        assertTrue(explosion.hits(new Position(1, 2)));
        assertTrue(explosion.hits(new Position(1, 3)));
        assertFalse(explosion.hits(new Position(1, 4)));
        assertTrue(map.blockAt(new Position(1, 4)).isEmpty());
        assertTrue(map.isWalkable(new Position(1, 4)));
        assertEquals(5, explosion.getAffected().size());
    }

    @Test
    void explosionDibuangSetelahDurasiHabis() {
        player.applyPowerUp(PowerUpType.FIRE_UP);
        bombManager.placeBomb(player);
        map.getBombs().get(0).update(3_000);
        Explosion explosion = explosions.get(0);

        explosion.update(Explosion.DURATION_MS);
        map.cleanup();

        assertTrue(map.getExplosions().isEmpty());
    }
}
