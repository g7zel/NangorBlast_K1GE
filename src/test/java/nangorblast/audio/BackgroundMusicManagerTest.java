package nangorblast.audio;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedInputStream;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioSystem;
import nangorblast.core.GameState;
import org.junit.jupiter.api.Test;

class BackgroundMusicManagerTest {

    @Test
    void packagedTrackIsValidPcmForJavaSound() throws Exception {
        try (var raw = BackgroundMusicManager.class.getResourceAsStream(BackgroundMusicManager.RESOURCE)) {
            assertNotNull(raw);
            try (var audio = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                assertEquals(22050.0f, audio.getFormat().getSampleRate());
                assertEquals(2, audio.getFormat().getChannels());
                assertEquals(16, audio.getFormat().getSampleSizeInBits());
                assertEquals(192L * 22050, audio.getFrameLength());
            }
        }
        assertNotNull(BackgroundMusicManager.class.getResource("/music/MUSIC_CREDITS.txt"));
    }

    @Test
    void startsPausesResumesAndRestartsAcrossRounds() throws Exception {
        RecordingPlayback player = new RecordingPlayback();
        BackgroundMusicManager manager = new BackgroundMusicManager(player, true);
        try {
            manager.updateState(GameState.PLAYING, 1);
            player.expect("start");
            manager.updateState(GameState.PLAYING, 1);
            assertNull(player.calls.poll(70, TimeUnit.MILLISECONDS));
            manager.updateState(GameState.PAUSED, 1);
            player.expect("pause");
            manager.updateState(GameState.PLAYING, 1);
            player.expect("resume");
            manager.updateState(GameState.WIN, 1);
            player.expect("stop");
            manager.updateState(GameState.PLAYING, 2);
            player.expect("start");
            manager.updateState(GameState.PAUSED, 2);
            player.expect("pause");
            manager.updateState(GameState.PLAYING, 3);
            player.expect("start");
            manager.updateState(GameState.LOSE, 3);
            player.expect("stop");
            manager.updateState(GameState.MENU, 3);
            player.expect("stop");
        } finally {
            manager.close();
        }
        player.expect("close");
        manager.updateState(GameState.PLAYING, 4);
        assertNull(player.calls.poll(70, TimeUnit.MILLISECONDS));
    }

    @Test
    void mutedManagerNeverStartsPlayback() throws Exception {
        RecordingPlayback player = new RecordingPlayback();
        BackgroundMusicManager manager = new BackgroundMusicManager(player, false);
        try {
            manager.updateState(GameState.PLAYING, 1);
            manager.updateState(GameState.PAUSED, 1);
            assertNull(player.calls.poll(80, TimeUnit.MILLISECONDS));
        } finally {
            manager.close();
        }
        player.expect("close");
    }

    @Test
    void backendFailureDoesNotEscapeIntoGameLoop() throws Exception {
        RecordingPlayback player = new RecordingPlayback() {
            @Override public void playLoop(boolean restart) {
                calls.add("unavailable");
                throw new IllegalStateException("No audio device");
            }
        };
        BackgroundMusicManager manager = new BackgroundMusicManager(player, true);
        try {
            assertDoesNotThrow(() -> manager.updateState(GameState.PLAYING, 1));
            player.expect("unavailable");
            manager.updateState(GameState.PAUSED, 1);
            player.expect("pause");
        } finally {
            manager.close();
        }
        player.expect("close");
    }

    private static class RecordingPlayback implements BackgroundMusicManager.Playback {
        final BlockingQueue<String> calls = new LinkedBlockingQueue<>();
        @Override public void playLoop(boolean restart) { calls.add(restart ? "start" : "resume"); }
        @Override public void pause() { calls.add("pause"); }
        @Override public void stopAndRewind() { calls.add("stop"); }
        @Override public void close() { calls.add("close"); }

        void expect(String value) throws InterruptedException {
            assertEquals(value, calls.poll(3, TimeUnit.SECONDS));
        }
    }
}
