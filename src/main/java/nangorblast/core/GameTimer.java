/*
 * NIM  :
 * Nama :
 */
package nangorblast.core;

public final class GameTimer {
    private static final long INITIAL_MS = 300_000;
    private long remainingMs = INITIAL_MS;

    public void tick(long deltaMs) {
        remainingMs = Math.max(0, remainingMs - deltaMs);
    }

    public void reset() {
        remainingMs = INITIAL_MS;
    }

    public boolean isFinished() {
        return remainingMs == 0;
    }

    public int getRemainingSeconds() {
        return (int) ((remainingMs + 999) / 1_000);
    }
}
