/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast.view.cli;

import java.io.PrintStream;
import java.util.Objects;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.view.View;

/** Renderer terminal untuk map, status, score, serta layar pause, WIN, dan LOSE. */
public class CliView implements View {
    private static final String CLEAR = "\u001b[H\u001b[2J";

    private final PrintStream out;
    private final boolean clearScreen;

    public CliView() {
        this(System.out, true);
    }

    /** @param clearScreen true untuk menghapus layar sebelum setiap render (nonaktifkan pada test). */
    public CliView(PrintStream out, boolean clearScreen) {
        this.out = Objects.requireNonNull(out);
        this.clearScreen = clearScreen;
    }

    @Override
    public void render(GameSnapshot snapshot) {
        if (snapshot.state() == GameState.MENU) {
            return; // menu dirender MenuScreen
        }
        StringBuilder frame = new StringBuilder();
        if (clearScreen) {
            frame.append(CLEAR);
        }
        for (String row : snapshot.map()) {
            frame.append(row).append(System.lineSeparator());
        }
        frame.append(String.format("Nyawa: %d | Score: %d | Waktu: %d detik | Bomb: %s%s%n",
                snapshot.lives(), snapshot.score(), snapshot.secondsLeft(),
                snapshot.selectedBomb(), snapshot.remoteUnlocked() ? " (remote siap)" : ""));
        if (snapshot.bossHealth() > 0) {
            frame.append(String.format("Boss: %d/%d HP%s | Musuh tersisa: %d%n",
                    snapshot.bossHealth(), snapshot.bossMaxHealth(),
                    snapshot.bossVulnerable() ? " (RENTAN - serang!)" : " (tidak rentan)",
                    snapshot.enemiesLeft()));
        } else {
            frame.append(String.format("Boss: kalah | Musuh tersisa: %d%n",
                    snapshot.enemiesLeft()));
        }
        frame.append(snapshot.remoteUnlocked()
                ? "Remote: siap -> tekan 3 pilih, B pasang, Q ledakkan"
                : "Remote: belum ada -> ambil 'r' dulu").append(System.lineSeparator());
        switch (snapshot.state()) {
            case PLAYING -> {
                if (!snapshot.message().isBlank()) {
                    frame.append(snapshot.message()).append(System.lineSeparator());
                }
                frame.append("WASD/Panah: gerak | B: bomb | 1/2/3: jenis bomb | Q: detonasi | P: pause")
                        .append(System.lineSeparator());
                frame.append("@ kamu | E patrol | C chase | H hatchling | B boss | D block | # dinding | I es | X pintu")
                        .append(System.lineSeparator());
                frame.append("1/2/3 bomb | * ledakan | + f s r h power-up | ! telegraph | ~ scythe | ^ slam")
                        .append(System.lineSeparator());
            }
            case PAUSED -> frame.append("-- PAUSE --").append(System.lineSeparator())
                    .append("[P] Lanjutkan | [R] Restart | [M] Menu utama").append(System.lineSeparator());
            case WIN -> appendGameOver(frame, "MENANG!", snapshot.score());
            case LOSE -> appendGameOver(frame, "KALAH - " + snapshot.message(), snapshot.score());
            default -> { }
        }
        out.print(frame);
        out.flush();
    }

    private static void appendGameOver(StringBuilder frame, String title, int score) {
        frame.append("== ").append(title).append(" ==").append(System.lineSeparator())
                .append(String.format("Score akhir: %d%n", score))
                .append("[R] Main lagi | [M] Menu utama").append(System.lineSeparator());
    }

    @Override
    public void showMessage(String message) {
        out.println(message);
        out.flush();
    }
}
