package nangorblast.audio;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import nangorblast.core.GameEvent;
import nangorblast.core.Subscriber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Observer audio asinkron; mixer atau file yang tidak tersedia tidak menghentikan game. */
public final class SoundManager implements Subscriber<GameEvent>, AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(SoundManager.class);

    interface PlayerBackend extends AutoCloseable {
        void play(SoundEffect effect);
        @Override void close();
    }

    private final PlayerBackend backend;
    private final boolean enabled;
    private final AtomicBoolean closed = new AtomicBoolean();
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(32),
            task -> {
                Thread thread = new Thread(task, "game-audio");
                thread.setDaemon(true);
                return thread;
            }, new ThreadPoolExecutor.DiscardPolicy());

    public SoundManager() {
        this(new ClipBackend(), Boolean.parseBoolean(System.getProperty("nangor.sound", "true")));
    }

    SoundManager(PlayerBackend backend, boolean enabled) {
        this.backend = backend;
        this.enabled = enabled;
    }

    @Override
    public synchronized void onEvent(GameEvent event) {
        SoundEffect effect = SoundEffect.fromEvent(event);
        if (effect == null || !enabled || closed.get()) return;
        worker.execute(() -> {
            try {
                backend.play(effect);
            } catch (RuntimeException error) {
                LOG.debug("Suara {} tidak dapat diputar", effect, error);
            }
        });
    }

    @Override
    public synchronized void close() {
        if (!closed.compareAndSet(false, true)) return;
        // Semua operasi Clip hidup di thread audio, termasuk cleanup.
        worker.getQueue().clear();
        worker.execute(backend::close);
        worker.shutdown();
    }

    private static final class ClipBackend implements PlayerBackend {
        private final Map<SoundEffect, Clip> clips = new EnumMap<>(SoundEffect.class);
        private final EnumSet<SoundEffect> unavailable = EnumSet.noneOf(SoundEffect.class);

        @Override
        public void play(SoundEffect effect) {
            if (unavailable.contains(effect)) return;
            Clip clip = clips.get(effect);
            try {
                if (clip == null) {
                    clip = load(effect);
                    clips.put(effect, clip);
                }
                // Efek berbeda dapat berbunyi bersamaan. Efek yang sama diulang
                // dari awal, sehingga jumlah mixer line tidak bertambah tanpa batas.
                clip.stop();
                clip.setFramePosition(0);
                clip.start();
            } catch (Exception error) {
                unavailable.add(effect);
                if (clip != null) clip.close();
                clips.remove(effect);
                LOG.debug("Audio {} tidak tersedia; game tetap berjalan", effect, error);
            }
        }

        private Clip load(SoundEffect effect) throws Exception {
            InputStream resource = SoundManager.class.getResourceAsStream(effect.resource());
            if (resource == null) throw new IllegalArgumentException("File suara tidak ditemukan");
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
                Clip clip = AudioSystem.getClip();
                try {
                    clip.open(audio);
                    return clip;
                } catch (Exception error) {
                    clip.close();
                    throw error;
                }
            }
        }

        @Override
        public void close() {
            for (Clip clip : clips.values()) {
                try {
                    clip.stop();
                    clip.close();
                } catch (RuntimeException ignored) { }
            }
            clips.clear();
        }
    }
}
