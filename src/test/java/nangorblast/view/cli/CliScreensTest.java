/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast.view.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.model.bomb.BombType;
import org.junit.jupiter.api.Test;

class CliScreensTest {
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

    private static BufferedReader input(String text) {
        return new BufferedReader(new StringReader(text));
    }

    private String output() {
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static GameSnapshot snapshot(GameState state, String message) {
        return new GameSnapshot(state, 3, 750, 120, BombType.NORMAL, false,
                8, 8, false, false, 5, List.of("#.#", "#.#"), List.of("#P#", "#.#"), message);
    }

    // --- MenuScreen ---

    @Test
    void menuReturnsChoiceForEachOption() throws IOException {
        assertEquals(MenuScreen.Choice.START, new MenuScreen(input("1\n"), out).show());
        assertEquals(MenuScreen.Choice.HOW_TO_PLAY, new MenuScreen(input("2\n"), out).show());
        assertEquals(MenuScreen.Choice.EXIT, new MenuScreen(input("3\n"), out).show());
    }

    @Test
    void menuShowsAllOptions() throws IOException {
        new MenuScreen(input("3\n"), out).show();
        assertTrue(output().contains("Start Game"));
        assertTrue(output().contains("How to Play"));
        assertTrue(output().contains("Exit"));
    }

    @Test
    void menuRepromptsOnInvalidInput() throws IOException {
        MenuScreen.Choice choice = new MenuScreen(input("x\n\n9\n 1 \n"), out).show();
        assertEquals(MenuScreen.Choice.START, choice);
        assertEquals(3, output().split("Pilihan tidak valid", -1).length - 1);
    }

    @Test
    void menuExitsOnEndOfInput() throws IOException {
        assertEquals(MenuScreen.Choice.EXIT, new MenuScreen(input(""), out).show());
    }

    // --- HowToPlayScreen ---

    @Test
    void howToPlayShowsGoalAndControlsThenWaitsForEnter() throws IOException {
        BufferedReader in = input("\nsisa");
        new HowToPlayScreen(in, out).show();
        String text = output();
        assertTrue(text.contains("Tujuan"));
        assertTrue(text.contains("Pasang bomb"));
        assertTrue(text.contains("Pause"));
        assertEquals("sisa", in.readLine());
    }

    // --- CliView ---

    @Test
    void playingShowsMapStatusAndHint() {
        new CliView(out, false).render(snapshot(GameState.PLAYING, "White Glacier"));
        String text = output();
        assertTrue(text.contains("#P#"));
        assertTrue(text.contains("Nyawa: 3 | Score: 750 | Waktu: 120 detik | Bomb: NORMAL"));
        assertTrue(text.contains("B: bomb"));
        assertFalse(text.contains("\u001b"));
    }

    @Test
    void pausedShowsPauseOptions() {
        new CliView(out, false).render(snapshot(GameState.PAUSED, "Pause"));
        String text = output();
        assertTrue(text.contains("PAUSE"));
        assertTrue(text.contains("[R] Restart"));
        assertTrue(text.contains("[M] Menu utama"));
    }

    @Test
    void winAndLoseShowFinalScore() {
        new CliView(out, false).render(snapshot(GameState.WIN, "Menang"));
        assertTrue(output().contains("MENANG"));
        assertTrue(output().contains("Score akhir: 750"));
        buffer.reset();
        new CliView(out, false).render(snapshot(GameState.LOSE, "Nyawa habis"));
        assertTrue(output().contains("KALAH"));
        assertTrue(output().contains("Score akhir: 750"));
    }

    @Test
    void menuStateRendersNothing() {
        new CliView(out, false).render(new GameSnapshot(GameState.MENU, 0, 0, 300,
                BombType.NORMAL, false, 8, 8, false, false, 0, List.of(), List.of(), ""));
        assertEquals("", output());
    }

    @Test
    void clearScreenEmitsAnsiSequence() {
        new CliView(out, true).render(snapshot(GameState.PLAYING, ""));
        assertTrue(output().startsWith("\u001b[H\u001b[2J"));
    }
}
