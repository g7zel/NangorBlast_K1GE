/*
 * NIM  : 18225045
 * Nama : Tristan Anthony Wijaya
 */
package nangorblast.model.map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import nangorblast.config.MapData;
import nangorblast.model.block.Block;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.block.IndestructibleBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombField;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.bomb.ExplosionField;
import nangorblast.model.bomb.PumpedBomb;
import nangorblast.model.bomb.RemoteBomb;
import nangorblast.model.boss.Mantis;
import nangorblast.model.enemy.ChaseEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.Hatchling;
import nangorblast.model.enemy.PatrolEnemy;
import nangorblast.model.entity.Player;
import nangorblast.model.powerup.PowerUpService;
import nangorblast.util.Direction;
import nangorblast.util.Grid;
import nangorblast.util.Position;

/** Runtime satu sesi White Glacier. Mutasi dilakukan di game-loop. */
public final class GameMap implements BombField, ExplosionField {
    /** Tuning tim (lihat README): 0.4 = satu tile tiap 1250 ms. */
    private static final double NORMAL_ENEMY_SPEED = 0.4;
    private static final long ENEMY_START_DELAY_MS = 4_000;
    /** Jarak Manhattan maksimum agar boss memulai serangan. */
    private static final int BOSS_ATTACK_RANGE = 5;

    private final MapData blueprint;
    private final Grid<Tile> tiles;
    private final Player player;
    private final List<Enemy> enemies = new ArrayList<>();
    private final Mantis boss;
    private final Map<Position, Bomb> bombs = new LinkedHashMap<>();
    private final Map<Explosion, Set<Position>> explosions = new LinkedHashMap<>();
    private final PowerUpService powerUps;

    public GameMap(MapData blueprint) {
        this(blueprint, RandomGenerator.getDefault(), () -> {});
    }

    public static GameMap spawnFrom(MapData data) {
        return new GameMap(data);
    }

    public static GameMap spawnFrom(MapData data, RandomGenerator random, Runnable onCollected) {
        return new GameMap(data, random, onCollected);
    }

    private GameMap(MapData data, RandomGenerator random, Runnable onCollected) {
        blueprint = Objects.requireNonNull(data);
        tiles = new Grid<>(data.height(), data.width());
        TileType[][] terrain = data.tiles();
        for (int row = 0; row < data.height(); row++) {
            for (int col = 0; col < data.width(); col++) {
                Position position = new Position(row, col);
                TileType type = terrain[row][col];
                Tile tile = new Tile(type);
                switch (type) {
                    case WALL -> tile.attachBlock(new IndestructibleBlock(position));
                    case DESTRUCTIBLE -> tile.attachBlock(new DestructibleBlock(position));
                    default -> { }
                }
                tiles.set(row, col, tile);
            }
        }

        player = new Player(data.playerSpawn());
        List<Position> spawns = data.enemySpawns();
        for (int index = 0; index < spawns.size(); index++) {
            Position spawn = spawns.get(index);
            Enemy enemy = index < 3
                    ? new PatrolEnemy(spawn, NORMAL_ENEMY_SPEED, Direction.RIGHT)
                    : new ChaseEnemy(spawn, NORMAL_ENEMY_SPEED, Direction.LEFT);
            enemy.setStartDelayMs(ENEMY_START_DELAY_MS);
            enemies.add(enemy);
        }
        boss = new Mantis(data.bossSpawn());
        boss.setAttackRange(BOSS_ATTACK_RANGE);
        if (Boolean.getBoolean("nangor.disableBoss")) {
            boss.setActive(false); // mode testing: boss + Hatchling tidak muncul
        }
        powerUps = new PowerUpService(this, random, player::applyPowerUp, onCollected);
        powerUps.ensureGuaranteedRemote();
    }

    public Player getPlayer() {
        return player;
    }

    public Mantis getBoss() {
        return boss;
    }

    public List<Enemy> getEnemies() {
        return List.copyOf(enemies);
    }

    public List<Bomb> getBombs() {
        return List.copyOf(bombs.values());
    }

    public List<Explosion> getExplosions() {
        return List.copyOf(explosions.keySet());
    }

    public int height() {
        return blueprint.height();
    }

    public int width() {
        return blueprint.width();
    }

    public PowerUpService getPowerUps() {
        return powerUps;
    }

    public Tile tileAt(Position position) {
        return tiles.contains(position) ? tiles.get(position.row(), position.col()) : null;
    }

    /** True bila posisi berada di dalam grid map. */
    public boolean contains(Position position) {
        return tiles.contains(position);
    }

    public Optional<Block> blockAt(Position position) {
        Tile tile = tileAt(position);
        return Optional.ofNullable(tile == null ? null : tile.getBlock());
    }

    /** Layer okupansi. Bom diprioritaskan bila baru dipasang pada tile Player. */
    public Optional<Object> occupantAt(Position position) {
        Object obstacle = blockingOccupantAt(position);
        if (obstacle != null) {
            return Optional.of(obstacle);
        }
        return player.isActive() && player.getPosition().equals(position)
                ? Optional.of(player) : Optional.empty();
    }

    private Object blockingOccupantAt(Position position) {
        Bomb bomb = bombs.get(position);
        if (bomb != null) {
            return bomb;
        }
        if (boss.isActive() && boss.getPosition().equals(position)) {
            return boss;
        }
        for (Enemy enemy : enemies) {
            if (enemy.isActive() && enemy.getPosition().equals(position)) {
                return enemy;
            }
        }
        return null;
    }

    /** Hanya terrain dan block. Gunakan canEnter untuk gerak Player. */
    public boolean isWalkable(Position position) {
        Tile tile = tileAt(position);
        return tile != null && tile.isWalkable();
    }

    public boolean canEnter(Position position) {
        return isWalkable(position) && blockingOccupantAt(position) == null;
    }

    /**
     * Gerak player (F01/F05): player boleh masuk tile enemy agar terjadi kontak
     * yang memberi damage, tetapi tetap diblokir block, bomb, dan boss.
     */
    public boolean canPlayerEnter(Position position) {
        if (!isWalkable(position)) {
            return false;
        }
        Object occupant = blockingOccupantAt(position);
        return occupant == null || occupant instanceof Enemy;
    }

    public boolean isIce(Position position) {
        Tile tile = tileAt(position);
        return tile != null && tile.getType() == TileType.ICE;
    }

    /** Mengembalikan posisi awal bila luncur berhenti atau posisi awal berada di lantai biasa. */
    public Position nextSlideStep(Position position, Direction direction) {
        Objects.requireNonNull(position);
        Position next = position.translate(Objects.requireNonNull(direction));
        return isIce(position) && canEnter(next) ? next : position;
    }

    public Position nextIceStep(Position position, Direction direction) {
        return nextSlideStep(position, direction);
    }

    public boolean isDestructibleSite(Position position) {
        return blueprint.contains(position) && blueprint.symbolAt(position) == 'D';
    }

    /** F04: ledakan Normal menghancurkan Destructible Block. */
    public boolean destroyBlock(Position position) {
        return destroyBlock(position, BombType.NORMAL);
    }

    /**
     * Menerapkan aturan F04 pada block di {@code position}. Block yang hancur
     * dilepas dari tile dan (khusus Destructible) diundi Power-Up F06.
     *
     * <p>Pemanggil tetap harus menghentikan penyebaran ledakan di tile block,
     * termasuk saat method ini mengembalikan false.
     *
     * @return true bila block hancur
     */
    public boolean destroyBlock(Position position, BombType bombType) {
        Block block = blockAt(position).orElse(null);
        if (block == null || !block.onHit(bombType)) {
            return false;
        }
        tiles.set(position.row(), position.col(), new Tile(TileType.FLOOR));
        powerUps.onDestructibleBlockDestroyed(position);
        return true;
    }

    public boolean addBomb(Position position, Bomb bomb) {
        Objects.requireNonNull(bomb);
        return canEnter(position) && !bombs.containsValue(bomb)
                && bombs.putIfAbsent(position, bomb) == null;
    }

    public Optional<Bomb> removeBomb(Position position) {
        return Optional.ofNullable(bombs.remove(position));
    }

    public void addExplosion(Explosion explosion, Set<Position> affected) {
        explosions.putIfAbsent(Objects.requireNonNull(explosion), Set.copyOf(affected));
    }

    public void removeExplosion(Explosion explosion) {
        explosions.remove(explosion);
    }

    public boolean hasExplosionAt(Position position) {
        return explosions.values().stream().anyMatch(area -> area.contains(position));
    }

    public boolean addEnemy(Enemy enemy) {
        Objects.requireNonNull(enemy);
        if (!canEnter(enemy.getPosition()) || occupantAt(enemy.getPosition()).isPresent()) {
            return false;
        }
        return enemies.add(enemy);
    }

    public void cleanup() {
        enemies.removeIf(enemy -> !enemy.isActive());
        explosions.keySet().removeIf(explosion -> !explosion.isActive());
    }

    public Optional<Position> nearestFree(Position origin) {
        if (!isWalkable(origin)) {
            return Optional.empty();
        }

        ArrayDeque<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin);
        while (!queue.isEmpty()) {
            Position current = queue.removeFirst();
            if (canEnter(current) && !hasExplosionAt(current)) {
                return Optional.of(current);
            }
            for (Direction direction : Direction.values()) {
                Position next = current.translate(direction);
                if (isWalkable(next) && visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return Optional.empty();
    }

    /** Lantai biasa yang bisa dicapai dari spawn tanpa menghancurkan block. */
    public Optional<Position> reachableRemoteTile() {
        Position spawn = blueprint.playerSpawn();
        ArrayDeque<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.add(spawn);
        visited.add(spawn);
        while (!queue.isEmpty()) {
            Position current = queue.removeFirst();
            if (!current.equals(spawn) && blueprint.symbolAt(current) == '.') {
                return Optional.of(current);
            }
            for (Direction direction : Direction.values()) {
                Position next = current.translate(direction);
                if (!canEnter(next)) {
                    continue;
                }
                Position step = nextSlideStep(next, direction);
                while (!step.equals(next)) {
                    next = step;
                    step = nextSlideStep(next, direction);
                }
                if (visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return Optional.empty();
    }

    /** Render terrain saja (tanpa entity/block overlay) untuk lapisan dasar GUI. */
    public List<String> renderTerrain() {
        char[][] cells = new char[blueprint.height()][blueprint.width()];
        for (int row = 0; row < cells.length; row++) {
            for (int col = 0; col < cells[row].length; col++) {
                cells[row][col] = tiles.get(row, col).getType().symbol();
            }
        }
        List<String> rows = new ArrayList<>(cells.length);
        for (char[] row : cells) {
            rows.add(new String(row));
        }
        return List.copyOf(rows);
    }

    public List<String> render() {
        return render(Map.of());
    }

    public List<String> render(Map<Position, Character> overlay) {
        char[][] cells = new char[blueprint.height()][blueprint.width()];
        for (int row = 0; row < cells.length; row++) {
            for (int col = 0; col < cells[row].length; col++) {
                cells[row][col] = tiles.get(row, col).getType().symbol();
            }
        }
        powerUps.overlay().forEach((position, symbol) -> put(cells, position, symbol));
        for (Enemy enemy : enemies) {
            if (enemy.isActive()) {
                char symbol = enemy instanceof Hatchling ? 'H'
                        : enemy instanceof ChaseEnemy ? 'C' : 'E';
                put(cells, enemy.getPosition(), symbol);
            }
        }
        if (boss.isActive()) {
            put(cells, boss.getPosition(), 'B');
        }
        bombs.forEach((position, bomb) -> put(cells, position, bombSymbol(bomb)));
        overlay.forEach((position, symbol) -> put(cells, position, symbol));
        explosions.values().forEach(area -> area.forEach(position -> put(cells, position, '*')));
        if (player.isActive()) {
            put(cells, player.getPosition(), '@');
        }

        List<String> rows = new ArrayList<>(cells.length);
        for (char[] row : cells) {
            rows.add(new String(row));
        }
        return List.copyOf(rows);
    }

    private char bombSymbol(Bomb bomb) {
        if (bomb instanceof RemoteBomb) {
            return '3';
        }
        return bomb instanceof PumpedBomb ? '2' : '1';
    }

    private void put(char[][] cells, Position position, char symbol) {
        if (tiles.contains(position)) {
            cells[position.row()][position.col()] = symbol;
        }
    }
}
