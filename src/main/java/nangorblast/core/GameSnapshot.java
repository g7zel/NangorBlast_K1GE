/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast.core;

import java.util.List;
import java.util.Objects;
import nangorblast.model.bomb.BombType;

/** Data immutable untuk View (F09.5). */
public record GameSnapshot(
        GameState state,
        int lives,
        int score,
        int secondsLeft,
        BombType selectedBomb,
        boolean remoteUnlocked,
        int bossHealth,
        int bossMaxHealth,
        boolean bossVulnerable,
        boolean playerInvulnerable,
        int enemiesLeft,
        List<String> terrain,
        List<String> map,
        String message,
        List<ActorSnapshot> actors,
        long roundId) {

    // Konstruktor kompatibel untuk CLI, fixture, dan pemanggil lama.
    public GameSnapshot(GameState state, int lives, int score, int secondsLeft,
            BombType selectedBomb, boolean remoteUnlocked, int bossHealth, int bossMaxHealth,
            boolean bossVulnerable, boolean playerInvulnerable, int enemiesLeft,
            List<String> terrain, List<String> map, String message) {
        this(state, lives, score, secondsLeft, selectedBomb, remoteUnlocked, bossHealth,
                bossMaxHealth, bossVulnerable, playerInvulnerable, enemiesLeft,
                terrain, map, message, List.of(), 0L);
    }

    public GameSnapshot {
        Objects.requireNonNull(state);
        Objects.requireNonNull(selectedBomb);
        terrain = List.copyOf(terrain);
        map = List.copyOf(map);
        actors = List.copyOf(actors);
        message = message == null ? "" : message;
    }
}
