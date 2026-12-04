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
 * Layar petunjuk permainan: tujuan, kontrol, dan simbol (F09.1).
 */
public class HowToPlayScreen {

    static final String TEXT = String.join(System.lineSeparator(),
            "=== HOW TO PLAY ===",
            "Tujuan : kalahkan semua Normal Enemy dan Boss Mantis, lalu capai pintu keluar (X).",
            "Kalah  : nyawa habis atau waktu habis.",
            "",
            "Kontrol:",
            "  W A S D / Panah  Bergerak",
            "  B                Pasang bomb",
            "  1                Pilih Normal Bomb",
            "  2 atau E         Pilih Pumped Bomb",
            "  3                Pilih Remote Bomb (butuh Remote Detonator)",
            "  Q                Ledakkan semua Remote Bomb",
            "  P                Pause / lanjutkan",
            "  R                Restart (saat pause, menang, atau kalah)",
            "  M                Kembali ke menu (saat pause, menang, atau kalah)",
            "",
            "Map White Glacier: Ice Tile membuat player meluncur sampai menabrak penghalang.",
            "",
            "Simbol map:",
            "  @ kamu | E patrol | C chase | H hatchling | B boss | D block | I ice | X pintu",
            "  # dinding | 1/2/3 bomb | * ledakan | + f s r h power-up",
            "  ! telegraph | ~ scythe swipe | ^ jump slam");

    private final BufferedReader in;
    private final PrintStream out;

    public HowToPlayScreen(BufferedReader in, PrintStream out) {
        this.in = Objects.requireNonNull(in);
        this.out = Objects.requireNonNull(out);
    }

    /** Menampilkan petunjuk, lalu menunggu Enter untuk kembali ke menu. */
    public void show() throws IOException {
        out.println();
        out.println(TEXT);
        out.println();
        out.print("Tekan Enter untuk kembali ke menu...");
        out.flush();
        in.readLine();
    }
}
