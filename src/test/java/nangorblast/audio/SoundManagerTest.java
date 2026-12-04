package nangorblast.audio;

import static org.junit.jupiter.api.Assertions.*;
import java.io.BufferedInputStream;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioSystem;
import nangorblast.core.GameEvent;
import org.junit.jupiter.api.Test;

class SoundManagerTest {
    @Test void allNineEffectsAreValidWavResources() throws Exception {
        assertEquals(9, SoundEffect.values().length);
        for (SoundEffect effect : SoundEffect.values()) {
            try (var raw = SoundManager.class.getResourceAsStream(effect.resource())) {
                assertNotNull(raw, effect.resource());
                try (var audio = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                    assertEquals(1, audio.getFormat().getChannels());
                    assertEquals(16, audio.getFormat().getSampleSizeInBits());
                    assertTrue(audio.getFrameLength() > 100);
                }
            }
        }
    }

    @Test void observerDispatchesOnlyMappedEventsAndClosesBackend() throws Exception {
        List<SoundEffect> played = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2);
        CountDownLatch closed = new CountDownLatch(1);
        SoundManager manager = new SoundManager(new SoundManager.PlayerBackend() {
            public void play(SoundEffect effect) { played.add(effect); done.countDown(); }
            public void close() { closed.countDown(); }
        }, true);
        try {
            manager.onEvent(GameEvent.PLAYER_REACHED_EXIT);
            manager.onEvent(GameEvent.BOMB_PLACED);
            manager.onEvent(GameEvent.POWERUP_COLLECTED);
            assertTrue(done.await(2, TimeUnit.SECONDS));
            assertEquals(List.of(SoundEffect.BOMB_PLACE, SoundEffect.POWER_UP), played);
        } finally { manager.close(); }
        assertTrue(closed.await(2, TimeUnit.SECONDS));
        manager.onEvent(GameEvent.GAME_WON);
        assertEquals(2, played.size());
    }

    @Test void soundDisabledDoesNotPlay() throws Exception {
        CountDownLatch closed = new CountDownLatch(1);
        List<SoundEffect> played = new CopyOnWriteArrayList<>();
        SoundManager manager = new SoundManager(new SoundManager.PlayerBackend() {
            public void play(SoundEffect effect) { played.add(effect); }
            public void close() { closed.countDown(); }
        }, false);
        manager.onEvent(GameEvent.GAME_WON);
        manager.close();
        assertTrue(closed.await(2, TimeUnit.SECONDS));
        assertTrue(played.isEmpty());
    }
}
