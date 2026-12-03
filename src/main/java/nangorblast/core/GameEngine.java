package nangorblast.core;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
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
import nangorblast.config.MapData;
import nangorblast.config.MapLoader;
import nangorblast.model.bomb.BombManager;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.bomb.ExplosionService;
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
            player = map.getPlayer();
            bombManager = new BombManager(freshMap);
            ExplosionService explosionService = new ExplosionService(freshMap);
            bombManager.addExplosionObserver(bomb -> {
                Explosion explosion = explosionService.explode(bomb);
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
        if (walkable == null) {
            movement.update(deltaMs);
        } else {
            movement.update(deltaMs, walkable);
        }
        Set<Updatable> updated = Collections.newSetFromMap(new IdentityHashMap<>());
        updated.add(player);
        for (var enemy : map.getEnemies()) {
            update(enemy, updated, deltaMs);
        }
        update(map.getBoss(), updated, deltaMs);
        for (var bomb : map.getBombs()) {
            update(bomb, updated, deltaMs);
        }
        for (var explosion : map.getExplosions()) {
            update(explosion, updated, deltaMs);
        }
        for (Updatable updatable : List.copyOf(updatables)) {
            update(updatable, updated, deltaMs);
        }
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
                    bombHandler.placeBomb(player);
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
        changeState(GameState.MENU, "White Glacier");
    }

    private void changeState(GameState next, String text) {
        inbox.clear();
        state = next;
        message = text;
    }

    private void publishSnapshot() {
        GameSnapshot next = new GameSnapshot(state, player == null ? 0 : player.getLives(),
                player == null ? 0 : score.getScore(), timer.getRemainingSeconds(),
                player == null ? BombType.NORMAL : player.getSelectedBomb(),
                player != null && player.isRemoteUnlocked(),
                map == null ? List.of() : mapRenderer == null ? map.render() : mapRenderer.get(),
                message);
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
    }
}
