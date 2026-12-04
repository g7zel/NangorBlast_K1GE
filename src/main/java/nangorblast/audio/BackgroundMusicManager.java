package nangorblast.audio;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import nangorblast.core.GameState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Musik latar mengikuti state permainan, bukan jumlah frame GUI.
 * Operasi mixer dan pemuatan track berjalan di thread sendiri agar
 * tidak menahan game-loop atau efek suara.
 */
public final class BackgroundMusicManager implements AutoCloseable {
    public static final String RESOURCE = "/music/bit_quest_loop.wav";
    private static final Logger LOG = LoggerFactory.getLogger(BackgroundMusicManager.class);

    interface Playback extends AutoCloseable {
        void playLoop(boolean restart);
        void pause();
        void stopAndRewind();
        @Override void close();
    }

    private record Request(GameState state, long roundId) {}

    private final Playback playback;
    private final boolean enabled;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "background-music");
        thread.setDaemon(true);
        return thread;
    });
    private Request desired = new Request(GameState.MENU, 0);
    private Request applied = desired;
    private boolean scheduled;
    private boolean closed;

    public BackgroundMusicManager() {
        this(new ClipPlayback(),
                Boolean.parseBoolean(System.getProperty("nangor.sound", "true"))
                        && Boolean.parseBoolean(System.getProperty("nangor.music", "true")));
    }

    BackgroundMusicManager(Playback playback, boolean enabled) {
        this.playback = Objects.requireNonNull(playback);
        this.enabled = enabled;
    }

    /**
     * Kirim perubahan state. roundId membedakan resume dari restart.
     * State berulang tidak menjadwalkan audio baru.
     */
    public synchronized void updateState(GameState state, long roundId) {
        if (closed || !enabled) return;
        Request next = new Request(Objects.requireNonNull(state), roundId);
        if (next.equals(desired)) return;
        desired = next;
        if (!scheduled) {
            scheduled = true;
            worker.execute(this::drain);
        }
    }

    private void drain() {
        while (true) {
            Request from;
            Request to;
            synchronized (this) {
                if (closed || desired.equals(applied)) {
                    scheduled = false;
                    return;
                }
                from = applied;
                to = desired;
            }
            // Tidak ada operasi perangkat audio saat memegang lock.
            try {
                switch (to.state()) {
                    case PLAYING -> {
                        boolean restart = from.roundId() != to.roundId()
                                || (from.state() != GameState.PLAYING && from.state() != GameState.PAUSED);
                        playback.playLoop(restart);
                    }
                    case PAUSED -> playback.pause();
                    case MENU, WIN, LOSE -> playback.stopAndRewind();
                }
            } catch (RuntimeException error) {
                LOG.debug("Musik latar tidak tersedia; permainan tetap berjalan", error);
            }
            synchronized (this) {
                applied = to;
            }
        }
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        // Cleanup mengikuti operasi audio yang mungkin masih berjalan.
        worker.execute(() -> {
            try {
                playback.close();
            } catch (RuntimeException error) {
                LOG.debug("Gagal menutup musik latar", error);
            }
        });
        worker.shutdown();
    }

    private static final class ClipPlayback implements Playback {
        private Clip clip;
        private boolean unavailable;

        @Override
        public void playLoop(boolean restart) {
            if (unavailable) return;
            try {
                if (clip == null) {
                    clip = openTrack();
                    restart = true;
                }
                if (restart) {
                    clip.stop();
                    clip.setFramePosition(0);
                }
                if (!clip.isRunning()) clip.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (Exception error) {
                unavailable = true;
                close();
                LOG.debug("Perangkat musik latar tidak tersedia", error);
            }
        }

        private Clip openTrack() throws Exception {
            InputStream resource = BackgroundMusicManager.class.getResourceAsStream(RESOURCE);
            if (resource == null) throw new IllegalArgumentException("File musik latar tidak ditemukan");
            try (InputStream input = new BufferedInputStream(resource);
                 AudioInputStream audio = AudioSystem.getAudioInputStream(input)) {
                Clip candidate = AudioSystem.getClip();
                try {
                    candidate.open(audio);
                    candidate.setLoopPoints(0, -1);
                    return candidate;
                } catch (Exception error) {
                    candidate.close();
                    throw error;
                }
            }
        }

        @Override
        public void pause() {
            if (clip != null) clip.stop();
        }

        @Override
        public void stopAndRewind() {
            if (clip != null) {
                clip.stop();
                clip.setFramePosition(0);
            }
        }

        @Override
        public void close() {
            if (clip != null) {
                try {
                    clip.stop();
                } finally {
                    try {
                        clip.close();
                    } finally {
                        clip = null;
                    }
                }
            }
        }
    }
}
