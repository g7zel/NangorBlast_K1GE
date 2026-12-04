package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import nangorblast.model.bomb.BombType;
import nangorblast.view.View;
import org.junit.jupiter.api.Test;

class SoundEventIntegrationTest {
    @Test void successfulActionsEmitEventsAndFailedPlacementDoesNot() throws Exception {
        GameEngine engine = new GameEngine(new View() {
            public void render(GameSnapshot snapshot) {}
            public void showMessage(String message) {}
        }, Path.of("config/maps/white_glacier.txt"));
        List<GameEvent> events = new CopyOnWriteArrayList<>();
        engine.events().subscribe(events::add);
        try {
            engine.start();
            waitFor(() -> engine.getSnapshot() != null && engine.getSnapshot().state() == GameState.PLAYING);
            long firstRound = engine.getSnapshot().roundId();
            assertTrue(engine.getSnapshot().actors().stream().anyMatch(a -> a.symbol() == '@'));
            engine.submit(GameAction.MOVE_DOWN);
            waitFor(() -> engine.getSnapshot().remoteUnlocked());
            assertTrue(events.contains(GameEvent.POWERUP_COLLECTED));
            engine.submit(GameAction.SELECT_REMOTE);
            waitFor(() -> engine.getSnapshot().selectedBomb() == BombType.REMOTE);
            engine.submit(GameAction.PLACE_BOMB);
            waitFor(() -> events.contains(GameEvent.BOMB_PLACED));
            engine.submit(GameAction.PLACE_BOMB);
            Thread.sleep(170);
            assertEquals(1L, events.stream().filter(e -> e == GameEvent.BOMB_PLACED).count());
            engine.submit(GameAction.DETONATE);
            waitFor(() -> events.contains(GameEvent.BOMB_EXPLODED) && events.contains(GameEvent.PLAYER_HIT));
            engine.setWinCondition(() -> true);
            waitFor(() -> engine.getSnapshot().state() == GameState.WIN);
            assertEquals(1L, events.stream().filter(e -> e == GameEvent.GAME_WON).count());
            engine.setWinCondition(null);
            engine.restart();
            waitFor(() -> engine.getSnapshot().roundId() > firstRound);
            assertEquals(GameState.PLAYING, engine.getSnapshot().state());
        } finally { engine.shutdown(); }
    }

    private static void waitFor(BooleanSupplier condition) throws Exception {
        long until = System.nanoTime() + 4_000_000_000L;
        while (!condition.getAsBoolean() && System.nanoTime() < until) Thread.sleep(20);
        assertTrue(condition.getAsBoolean(), "Timed out waiting for engine");
    }
}
