/*
 * NIM  :
 * Nama :
 */
package nangorblast.core;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;
import nangorblast.audio.BackgroundMusicManager;
import nangorblast.audio.SoundManager;
import nangorblast.config.MapData;
import nangorblast.config.MapLoader;
import nangorblast.model.bomb.BombManager;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.bomb.ExplosionService;
import nangorblast.model.boss.Boss;
import nangorblast.model.boss.attack.JumpSlam;
import nangorblast.model.enemy.ChaseEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.Hatchling;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Player;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.IceMovement;
import nangorblast.score.ScoreManager;
import nangorblast.util.Direction;
import nangorblast.util.Position;
import nangorblast.view.View;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GameEngine {
    private static final Logger LOG = LoggerFactory.getLogger(GameEngine.class);
    private static final long TICK_MS = 50;
    private final View view;
    private final Path mapPath;
    private final BlockingQueue<GameAction> inbox = new LinkedBlockingQueue<>();
    private final EventBus<GameEvent> events = new EventBus<>();
    private final GameTimer timer = new GameTimer();
    private final ScoreManager score = new ScoreManager();
    private final SoundManager sounds = new SoundManager();
    private final BackgroundMusicManager music = new BackgroundMusicManager();
    private final Map<Entity, Long> actorIds = new IdentityHashMap<>();
    private long actorSequence;
    private long roundId;
    private final List<Updatable> updatables = new ArrayList<>();
    private final List<Runnable> resetHooks = new ArrayList<>();
    private final ScheduledExecutorService loop;
    private volatile Thread loopThread;
    private volatile GameState state = GameState.MENU;
    private volatile GameSnapshot snapshot;
    private volatile CompletableFuture<Void> round = CompletableFuture.completedFuture(null);

    private GameMap map;
    private MapData mapData;
    private Player player;
    private IceMovement movement;
    private BombHandler bombHandler;
    private BombManager bombManager;
    private Predicate<Position> walkable;
    private Supplier<List<String>> mapRenderer;
    private BooleanSupplier winCondition;
    private UnaryOperator<Position> respawnResolver;
    private String message = "White Glacier";

    public GameEngine(View view, Path mapPath) {
        this.view = Objects.requireNonNull(view);
        this.mapPath = Objects.requireNonNull(mapPath);
        events.subscribe(score);
        events.subscribe(sounds);
        loop = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "game-loop");
            thread.setDaemon(true);
            loopThread = thread;
            return thread;
        });
        loop.scheduleAtFixedRate(() -> tick(TICK_MS), 0, TICK_MS, TimeUnit.MILLISECONDS);
    }

    private void onLoop(Runnable command) {
        if (Thread.currentThread() == loopThread) {
            command.run();
        } else if (!loop.isShutdown()) {
            loop.execute(command);
        }
    }

    public void start() {
        onLoop(() -> {
            if (state == GameState.MENU) {
                initialize(false);
            }
        });
    }

    public void begin() { start(); }
    public void submit(GameAction action) {
        if (!loop.isShutdown()) {
            inbox.offer(action);
        }
    }
    public GameState getState() { return state; }
    public GameSnapshot getSnapshot() { return snapshot; }
    public EventBus<GameEvent> events() { return events; }

    // Akses objek mutable ini dari thread game-loop saat integrasi modul.
    public GameMap getMap() { return map; }
    public Player getPlayer() { return player; }

    private void initialize(boolean restart) {
        try {
            MapData data = restart ? mapData : new MapLoader().load(mapPath);
            GameMap freshMap = GameMap.spawnFrom(data, RandomGenerator.getDefault(),
                    () -> events.publish(GameEvent.POWERUP_COLLECTED));
            if (!restart) {
                round = new CompletableFuture<>();
            }
            mapData = data;
            map = freshMap;
            actorIds.clear();
            roundId++;
            player = map.getPlayer();
            for (Enemy enemy : freshMap.getEnemies()) {
                enemy.setMap(freshMap);
            }
            freshMap.getBoss().setMap(freshMap);
            bombManager = new BombManager(freshMap);
            ExplosionService explosionService = new ExplosionService(freshMap);
            bombManager.addExplosionObserver(bomb -> {
                events.publish(GameEvent.BOMB_EXPLODED);
                Explosion explosion = explosionService.explode(bomb);
                damageEnemies(explosion, bomb.getType());
                if (explosion.hits(player.getPosition())) {
                    damagePlayer();
                }
            });
            bombHandler = bombManager;
            movement = new IceMovement(map, player, this::onPlayerEntered);
            score.reset();
            timer.reset();
            inbox.clear();
            for (Runnable hook : List.copyOf(resetHooks)) {
                hook.run();
            }
            changeState(GameState.PLAYING, "White Glacier");
        } catch (Exception error) {
            fail(error);
        }
        publishSnapshot();
    }

    private void fail(Exception error) {
        LOG.error("Permainan gagal dijalankan", error);
        returnToMenu();
        view.showMessage(error.getMessage());
    }

    public void tick(long deltaMs) {
        if (Thread.currentThread() != loopThread) {
            throw new IllegalStateException("Tick harus berjalan di game-loop.");
        }
        try {
            GameState previous = state;
            for (GameAction action; (action = inbox.poll()) != null;) {
                handle(action);
                if (state != previous) {
                    break;
                }
            }
            if (state == GameState.PLAYING && previous == GameState.PLAYING) {
                simulate(deltaMs);
            }
            publishSnapshot();
        } catch (RuntimeException error) {
            fail(error);
            publishSnapshot();
        }
    }

    private void simulate(long deltaMs) {
        player.update(deltaMs);
        boolean wasSliding = movement.isSliding();
        if (walkable == null) {
            movement.update(deltaMs);
        } else {
            movement.update(deltaMs, walkable);
        }
        if (!wasSliding && movement.isSliding()) events.publish(GameEvent.ICE_SLIDE_STARTED);
        Set<Updatable> updated = Collections.newSetFromMap(new IdentityHashMap<>());
        updated.add(player);
        Position playerPosition = player.getPosition();
        for (var enemy : map.getEnemies()) {
            if (enemy instanceof ChaseEnemy chaser) {
                chaser.setTargetPosition(playerPosition);
            } else if (enemy instanceof Hatchling hatchling) {
                hatchling.setTargetPosition(playerPosition);
            }
            update(enemy, updated, deltaMs);
        }
        Boss boss = map.getBoss();
        boolean wasWarning = boss.isWarningActive();
        boss.setPlayerPosition(playerPosition);
        update(boss, updated, deltaMs);
        if (!wasWarning && boss.isWarningActive()) events.publish(GameEvent.BOSS_WARNING);
        for (var bomb : map.getBombs()) {
            update(bomb, updated, deltaMs);
        }
        for (var explosion : map.getExplosions()) {
            update(explosion, updated, deltaMs);
        }
        for (Updatable updatable : List.copyOf(updatables)) {
            update(updatable, updated, deltaMs);
        }
        applyContactDamage();
        map.cleanup();
        if (state != GameState.PLAYING) {
            return;
        }
        timer.tick(deltaMs);
        if (timer.isFinished()) {
            changeState(GameState.LOSE, "Waktu habis");
        } else if (hasWon()) {
            score.finalizeWin(player.getLives(), timer.getRemainingSeconds());
            changeState(GameState.WIN, "Menang");
        }
    }

    private void update(Object object, Set<Updatable> updated, long deltaMs) {
        if (state == GameState.PLAYING && object instanceof Updatable item
                && updated.add(item)) {
            item.update(deltaMs);
        }
    }

    /** Ledakan F03: damage musuh dan boss; boss hanya menerima damage saat rentan. */
    private void damageEnemies(Explosion explosion, BombType bombType) {
        for (Enemy enemy : List.copyOf(map.getEnemies())) {
            if (!enemy.isActive() || !explosion.hits(enemy.getPosition())) {
                continue;
            }
            enemy.onHit();
            if (!enemy.isActive() && enemy.getScoreValue() > 0) {
                events.publish(GameEvent.ENEMY_KILLED);
            }
        }

        Boss boss = map.getBoss();
        if (boss.isActive() && boss.isVulnerable() && explosion.hits(boss.getPosition())) {
            boss.takeHit(bombType == BombType.PUMPED ? 2 : 1);
            if (!boss.isActive()) {
                events.publish(GameEvent.BOSS_KILLED);
            }
        }
    }

    /** Kontak player dengan Normal Enemy dan serangan boss (F01/F05). */
    private void applyContactDamage() {
        if (state != GameState.PLAYING || player.isInvulnerable()) {
            return;
        }
        for (Enemy enemy : map.getEnemies()) {
            if (enemy.isActive() && enemy.getPosition().equals(player.getPosition())) {
                damagePlayer();
                return;
            }
        }
        Boss boss = map.getBoss();
        if (boss.isActive() && boss.getPosition().equals(player.getPosition())) {
            damagePlayer(); // kontak boss, misalnya setelah Wall Crawl
            return;
        }
        if (boss.isActive() && boss.isAttackActive()
                && boss.getActiveAttackCells().contains(player.getPosition())) {
            damagePlayer();
        }
    }

    /**
     * Render map + penanda serangan boss: '!' saat warning, 'x' saat serangan aktif.
     */
    private List<String> renderMap() {
        List<String> rows = mapRenderer == null ? map.render() : mapRenderer.get();
        Boss boss = map.getBoss();
        List<Position> warnings = boss.getWarningCells();
        List<Position> attacks = boss.getActiveAttackCells();
        if (warnings.isEmpty() && attacks.isEmpty()) {
            return rows;
        }
        List<String> overlaid = new ArrayList<>(rows);
        putSymbol(overlaid, warnings, '!');
        char attackSymbol = boss.getAttackPattern() instanceof JumpSlam ? '^' : '~';
        putSymbol(overlaid, attacks, attackSymbol);
        return List.copyOf(overlaid);
    }

    private static void putSymbol(List<String> rows, List<Position> positions, char symbol) {
        for (Position position : positions) {
            if (position.row() < 0 || position.row() >= rows.size()) {
                continue;
            }
            String row = rows.get(position.row());
            if (position.col() < 0 || position.col() >= row.length()) {
                continue;
            }
            char current = row.charAt(position.col());
            if (current != '.' && current != 'I' && current != 'X') {
                continue; // jangan menutupi player, enemy, boss, bomb, atau ledakan
            }
            StringBuilder line = new StringBuilder(row);
            line.setCharAt(position.col(), symbol);
            rows.set(position.row(), line.toString());
        }
    }

    private boolean hasWon() {
        if (winCondition != null) {
            return winCondition.getAsBoolean();
        }
        return map.getEnemies().isEmpty() && !map.getBoss().isActive()
                && player.getPosition().equals(mapData.exit());
    }

    private void handle(GameAction action) {
        switch (action) {
            case PAUSE -> {
                if (state == GameState.PLAYING) pause();
                else if (state == GameState.PAUSED) resume();
            }
            case RESTART -> restart();
            case QUIT_TO_MENU -> {
                if (state == GameState.PAUSED || state == GameState.WIN
                        || state == GameState.LOSE) returnToMenu();
            }
            default -> {
                if (state == GameState.PLAYING) handlePlaying(action);
            }
        }
    }

    private void handlePlaying(GameAction action) {
        switch (action) {
            case MOVE_UP -> movement.requestMove(Direction.UP);
            case MOVE_DOWN -> movement.requestMove(Direction.DOWN);
            case MOVE_LEFT -> movement.requestMove(Direction.LEFT);
            case MOVE_RIGHT -> movement.requestMove(Direction.RIGHT);
            case SELECT_NORMAL -> {
                player.selectBomb(BombType.NORMAL);
                message = "White Glacier";
            }
            case SELECT_PUMPED -> {
                player.selectBomb(BombType.PUMPED);
                message = "White Glacier";
            }
            case SELECT_REMOTE -> {
                if (!player.selectBomb(BombType.REMOTE)) {
                    message = "Ambil Remote Detonator untuk membuka Remote Bomb";
                } else {
                    message = "White Glacier";
                }
            }
            case PLACE_BOMB -> {
                if (bombHandler != null) {
                    int before = map.getBombs().size();
                    bombHandler.placeBomb(player);
                    if (map.getBombs().size() > before) events.publish(GameEvent.BOMB_PLACED);
                } else {
                    message = "Modul bomb belum terpasang";
                }
            }
            case DETONATE -> {
                if (bombHandler != null) {
                    bombHandler.detonateAll(player);
                } else {
                    message = "Modul bomb belum terpasang";
                }
            }
            default -> { }
        }
    }

    private void onPlayerEntered(Position position) {
        map.getPowerUps().onPlayerEntered(position);
        if (position.equals(mapData.exit())) {
            events.publish(GameEvent.PLAYER_REACHED_EXIT);
        }
        if (map.hasExplosionAt(position)) {
            damagePlayer();
        }
    }

    public void damagePlayer() {
        onLoop(() -> {
            if (state != GameState.PLAYING || !player.takeDamage()) return;
            movement.reset();
            events.publish(GameEvent.PLAYER_HIT);
            if (player.getLives() == 0) {
                changeState(GameState.LOSE, "Nyawa habis");
            } else {
                Position spawn = mapData.playerSpawn();
                player.respawn(respawnResolver == null
                        ? map.nearestFree(spawn).orElse(spawn) : respawnResolver.apply(spawn));
            }
        });
    }

    public void pause() {
        onLoop(() -> {
            if (state == GameState.PLAYING) changeState(GameState.PAUSED, "Pause");
        });
    }

    public void resume() {
        onLoop(() -> {
            if (state == GameState.PAUSED) changeState(GameState.PLAYING, "White Glacier");
        });
    }

    public void restart() {
        onLoop(() -> {
            if (state == GameState.PAUSED || state == GameState.WIN || state == GameState.LOSE) {
                initialize(true);
            }
        });
    }

    public void stop() { onLoop(this::returnToMenu); }

    private void returnToMenu() {
        map = null;
        player = null;
        movement = null;
        mapData = null;
        actorIds.clear();
        changeState(GameState.MENU, "White Glacier");
    }

    private void changeState(GameState next, String text) {
        inbox.clear();
        GameState previous = state;
        state = next;
        message = text;
        music.updateState(next, roundId);
        if (previous != next) {
            if (next == GameState.WIN) events.publish(GameEvent.GAME_WON);
            if (next == GameState.LOSE) events.publish(GameEvent.GAME_LOST);
        }
    }

    /** Ekstrak entitas yang terlihat, sesuai prioritas overlay map. */
    private List<ActorSnapshot> actors(List<String> rows) {
        if (map == null) return List.of();
        actorIds.keySet().removeIf(entity -> !entity.isActive());
        Map<Position, ActorSnapshot> visible = new LinkedHashMap<>();
        for (Enemy enemy : map.getEnemies()) {
            char symbol = enemy instanceof Hatchling ? 'H' : enemy instanceof ChaseEnemy ? 'C' : 'E';
            addActor(visible, rows, enemy, symbol, 180L);
        }
        addActor(visible, rows, map.getBoss(), 'B', 180L);
        // Transisi player menyesuaikan speed, selalu lebih singkat dari cooldown.
        addActor(visible, rows, player, '@', Math.min(200L, (long)(800.0 / player.getSpeed())));
        return List.copyOf(visible.values());
    }

    private void addActor(Map<Position, ActorSnapshot> visible, List<String> rows,
            Entity entity, char symbol, long transitionMs) {
        if (entity == null || !entity.isActive()) return;
        Position pos = entity.getPosition();
        if (pos.row() < 0 || pos.row() >= rows.size() || pos.col() < 0
                || pos.col() >= rows.get(pos.row()).length()
                || rows.get(pos.row()).charAt(pos.col()) != symbol) return;
        long id = actorIds.computeIfAbsent(entity, ignored -> ++actorSequence);
        visible.put(pos, new ActorSnapshot(id, symbol, pos, transitionMs));
    }

    private void publishSnapshot() {
        List<String> rows = map == null ? List.of() : renderMap();
        GameSnapshot next = new GameSnapshot(state, player == null ? 0 : player.getLives(),
                player == null ? 0 : score.getScore(), timer.getRemainingSeconds(),
                player == null ? BombType.NORMAL : player.getSelectedBomb(),
                player != null && player.isRemoteUnlocked(),
                map == null || !map.getBoss().isActive() ? 0 : map.getBoss().getHealth(),
                map == null ? 0 : map.getBoss().getMaxHealth(),
                map != null && map.getBoss().isActive() && map.getBoss().isVulnerable(),
                player != null && player.isInvulnerable(),
                map == null ? 0 : map.getEnemies().size(),
                map == null ? List.of() : map.renderTerrain(),
                rows, message, actors(rows), roundId);
        if (!next.equals(snapshot)) {
            snapshot = next;
            view.render(next);
        }
        if (state == GameState.MENU || state == GameState.WIN || state == GameState.LOSE) {
            round.complete(null);
        }
    }

    public void addUpdatable(Updatable item) {
        onLoop(() -> {
            if (!updatables.contains(item)) {
                updatables.add(item);
            }
        });
    }
    public void addResetHook(Runnable hook) { onLoop(() -> resetHooks.add(hook)); }
    public void setWalkable(Predicate<Position> hook) { onLoop(() -> walkable = hook); }
    public void setMapRenderer(Supplier<List<String>> hook) { onLoop(() -> mapRenderer = hook); }
    public void setWinCondition(BooleanSupplier hook) { onLoop(() -> winCondition = hook); }
    public void setBombHandler(BombHandler hook) { onLoop(() -> bombHandler = hook); }
    public void setRespawnResolver(UnaryOperator<Position> hook) {
        onLoop(() -> respawnResolver = hook);
    }

    public void awaitFinished() throws InterruptedException, ExecutionException {
        loop.submit(() -> round).get().get();
    }

    public void shutdown() {
        round.complete(null);
        loop.shutdownNow();
        events.unsubscribe(sounds);
        sounds.close();
        music.close();
    }
}
