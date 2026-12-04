/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import nangorblast.controller.InputHandler;
import nangorblast.controller.JLineKeySource;
import nangorblast.controller.PlayerController;
import nangorblast.core.GameEngine;
import nangorblast.core.GameState;
import nangorblast.view.cli.CliView;
import nangorblast.view.cli.HowToPlayScreen;
import nangorblast.view.cli.MenuScreen;
import nangorblast.view.gui.GuiView;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

/** Entry point Nangor Blast: menu utama, lalu sesi permainan (F09). */
public class Main {
    private static final Path DEFAULT_MAP = Path.of("config/maps/white_glacier.txt");
    private static final long START_TIMEOUT_MS = 3_000;

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length > 0 && "--gui".equals(args[0])) {
            GuiView.launch(args.length > 1 ? Path.of(args[1]) : DEFAULT_MAP);
            return;
        }
        Path mapPath = args.length > 0 ? Path.of(args[0]) : DEFAULT_MAP;
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        MenuScreen menu = new MenuScreen(in, System.out);
        HowToPlayScreen howToPlay = new HowToPlayScreen(in, System.out);
        GameEngine engine = new GameEngine(new CliView(), mapPath);
        try {
            boolean running = true;
            while (running) {
                switch (menu.show()) {
                    case START -> play(engine);
                    case HOW_TO_PLAY -> howToPlay.show();
                    case EXIT -> running = false;
                }
            }
        } finally {
            engine.shutdown();
        }
    }

    /** Satu sesi permainan: terminal raw mode selama state bukan MENU. */
    private static void play(GameEngine engine) throws IOException, InterruptedException {
        try (Terminal terminal = TerminalBuilder.builder().system(true).build()) {
            Attributes saved = terminal.enterRawMode();
            try (InputHandler input = new InputHandler(
                    new JLineKeySource(terminal), new PlayerController(), engine::submit)) {
                input.start();
                engine.start();
                awaitReturnToMenu(engine);
            } finally {
                terminal.setAttributes(saved);
            }
        }
    }

    /** Menunggu engine keluar dari MENU (mulai), lalu kembali ke MENU (pemain memilih menu / gagal memuat map). */
    private static void awaitReturnToMenu(GameEngine engine) throws InterruptedException {
        long deadline = System.currentTimeMillis() + START_TIMEOUT_MS;
        while (engine.getState() == GameState.MENU && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        while (engine.getState() != GameState.MENU) {
            Thread.sleep(50);
        }
    }
}
