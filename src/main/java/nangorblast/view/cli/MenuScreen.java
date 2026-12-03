/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast.view.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Objects;

/**
 * Menu utama: Start Game, How to Play, Exit (F09.1).
 * Membaca satu baris per pilihan; input tidak valid menampilkan pesan dan meminta ulang.
 */
public class MenuScreen {

    /** Pilihan pada menu utama. */
    public enum Choice { START, HOW_TO_PLAY, EXIT }

    private final BufferedReader in;
    private final PrintStream out;

    public MenuScreen(BufferedReader in, PrintStream out) {
        this.in = Objects.requireNonNull(in);
        this.out = Objects.requireNonNull(out);
    }

    /**
     * Menampilkan menu sampai pemain memberi pilihan valid.
     *
     * @return pilihan pemain; {@link Choice#EXIT} jika input sudah habis (EOF)
     */
    public Choice show() throws IOException {
        printMenu();
        while (true) {
            String line = in.readLine();
            if (line == null) {
                return Choice.EXIT;
            }
            switch (line.trim()) {
                case "1" -> {
                    return Choice.START;
                }
                case "2" -> {
                    return Choice.HOW_TO_PLAY;
                }
                case "3" -> {
                    return Choice.EXIT;
                }
                default -> {
                    out.println("Pilihan tidak valid. Masukkan 1, 2, atau 3.");
                    out.print("> ");
                    out.flush();
                }
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println("=== NANGOR BLAST ===");
        out.println("1. Start Game");
        out.println("2. How to Play");
        out.println("3. Exit");
        out.print("> ");
        out.flush();
    }
}
