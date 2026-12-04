/*
 * NIM  : 18225097
 * Nama : Fayza Kamilia
 */
package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import nangorblast.core.GameAction;
import nangorblast.core.GameEngine;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.view.View;
import nangorblast.util.Position;

/**
 * GUI placeholder (Swing) untuk tahap testing.
 *
 * <p>Sprite diambil otomatis dari {@code src/main/resources/assets/}. Kalau file
 * tidak ada, sel digambar sebagai kotak warna + huruf. Nama file yang dipakai
 * tercantum di {@code assets/README.md}.
 */
public final class GuiView implements View {

    /** Simbol map tetap -> nama file asset. */
    private static final Map<Character, String> ASSET_FILES = new LinkedHashMap<>();

    static {
        ASSET_FILES.put('E', "enemy_patrol.png");
        ASSET_FILES.put('C', "enemy_chase.png");
        ASSET_FILES.put('H', "hatchling.png");
        ASSET_FILES.put('#', "tile_wall.png");
        ASSET_FILES.put('.', "tile_floor.png");
        ASSET_FILES.put('D', "tile_block.png");
        ASSET_FILES.put('I', "tile_ice.png");
        ASSET_FILES.put('1', "bomb_natural.png");
        ASSET_FILES.put('2', "bomb_pumped.png");
        ASSET_FILES.put('3', "bomb_remote.png");
        ASSET_FILES.put('*', "explosion.png");
        ASSET_FILES.put('+', "powerup_bomb.png");
        ASSET_FILES.put('f', "powerup_fire.png");
        ASSET_FILES.put('s', "powerup_speed.png");
        ASSET_FILES.put('r', "powerup_remote.png");
        ASSET_FILES.put('h', "powerup_heart.png");
        ASSET_FILES.put('!', "fx_telegraph.png");
        ASSET_FILES.put('~', "fx_scythe.png");
        ASSET_FILES.put('^', "fx_slam.png");
    }

    private final Map<Character, BufferedImage> images = new LinkedHashMap<>();
    private final List<BufferedImage> playerFrames = new ArrayList<>();
    private JFrame frame;
    private final MapPanel panel = new MapPanel();
    private volatile GameSnapshot pendingSnapshot;
    private GameSnapshot snapshot; // hanya EDT
    private volatile String notice = "";
    private final ActorAnimator animator = new ActorAnimator();
    private final Map<Integer, GameAction> heldMoves = new LinkedHashMap<>();
    private final Set<Integer> heldActions = new HashSet<>();
    private long lastMoveNanos;
    private int animationFrame;
    private final Timer animation = new Timer(16, event -> updateFrame());

    /** GUI menargetkan ~60 fps; engine tetap tick 50 ms. */
    void updateFrame() {
        long now = System.nanoTime();
        GameSnapshot latest = pendingSnapshot;
        boolean changed = latest != snapshot;
        if (changed && latest != null) {
            animator.accept(latest, now);
            snapshot = latest;
            if (snapshot.state() != GameState.PLAYING) heldMoves.clear();
        }
        if (engine != null && snapshot != null && snapshot.state() == GameState.PLAYING) {
            if (!heldMoves.isEmpty() && now - lastMoveNanos >= 30_000_000L) {
                GameAction direction = null;
                for (GameAction move : heldMoves.values()) direction = move;
                if (direction != null) engine.submit(direction);
                lastMoveNanos = now;
            }
            animationFrame = (int) Math.floorMod(now / 240_000_000L, 2);
            panel.repaint();
        } else if (changed) {
            panel.repaint();
        }
    }

    private BufferedImage bossNormal;
    private BufferedImage playerRed;
    private BufferedImage homeScreen;
    private BufferedImage gameOver;
    private BufferedImage bossVulnerable;
    private BufferedImage exitClosed;
    private BufferedImage exitOpen;
    private BufferedImage heartIcon;
    private BufferedImage clockIcon;

    private GameEngine engine;
    private boolean bossVulnerableNow;
    private boolean exitOpenNow;
    private boolean playerInvulnerableNow;

    GuiView() {
        loadAssets();
    }

    JComponent component() { return panel; }

    /** Membuka window GUI lalu langsung memulai sesi permainan. */
    public static void launch(Path mapPath) {
        SwingUtilities.invokeLater(() -> {
            GuiView view = new GuiView();
            GameEngine gameEngine = new GameEngine(view, mapPath);
            view.bind(gameEngine);
            view.showWindow();
        });
    }

    private void showWindow() {
        frame = new JFrame("Nangor Blast - White Glacier");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setContentPane(panel);
        frame.setPreferredSize(new Dimension(980, 760));
        frame.addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent event) {
                heldMoves.clear();
                heldActions.clear();
            }
        });
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeGame();
            }
        });
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        animation.start();
    }

    void bind(GameEngine gameEngine) {
        this.engine = gameEngine;
        JComponent target = panel;
        target.setFocusable(true);
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "quit");
        target.getActionMap().put("quit", action(this::closeGame));
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "start");
        target.getActionMap().put("start", action(() -> engine.start()));

        bindKey(target, KeyEvent.VK_W, GameAction.MOVE_UP);
        bindMenuAware(target, KeyEvent.VK_S, GameAction.MOVE_DOWN, engine::start);
        bindKey(target, KeyEvent.VK_A, GameAction.MOVE_LEFT);
        bindKey(target, KeyEvent.VK_D, GameAction.MOVE_RIGHT);
        bindKey(target, KeyEvent.VK_UP, GameAction.MOVE_UP);
        bindKey(target, KeyEvent.VK_DOWN, GameAction.MOVE_DOWN);
        bindKey(target, KeyEvent.VK_LEFT, GameAction.MOVE_LEFT);
        bindKey(target, KeyEvent.VK_RIGHT, GameAction.MOVE_RIGHT);
        bindKey(target, KeyEvent.VK_B, GameAction.PLACE_BOMB);
        bindKey(target, KeyEvent.VK_1, GameAction.SELECT_NORMAL);
        bindKey(target, KeyEvent.VK_2, GameAction.SELECT_PUMPED);
        bindKey(target, KeyEvent.VK_3, GameAction.SELECT_REMOTE);
        bindQuitOrDetonate(target);
        bindKey(target, KeyEvent.VK_P, GameAction.PAUSE);
        bindKey(target, KeyEvent.VK_R, GameAction.RESTART);
        bindKey(target, KeyEvent.VK_M, GameAction.QUIT_TO_MENU);
    }

    private void closeGame() {
        animation.stop();
        heldMoves.clear();
        heldActions.clear();
        if (engine != null) engine.shutdown();
        if (frame != null) frame.dispose();
    }

    private void bindKey(JComponent target, int keyCode, GameAction gameAction) {
        boolean movement = switch (gameAction) {
            case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> true;
            default -> false;
        };
        // ID per tombol menjaga kombinasi WASD + panah tetap benar.
        String press = "press-" + keyCode;
        String release = "release-" + keyCode;
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyCode, 0, false), press);
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyCode, 0, true), release);
        target.getActionMap().put(press, action(() -> {
            if (movement) {
                // Abaikan auto-repeat OS; timer memasok input arah setiap ~32 ms.
                if (heldMoves.containsKey(keyCode)) return;
                if (snapshot == null || snapshot.state() != GameState.PLAYING) return;
                heldMoves.put(keyCode, gameAction);
                engine.submit(gameAction);
                lastMoveNanos = System.nanoTime();
            } else if (heldActions.add(keyCode)) {
                engine.submit(gameAction);
            }
        }));
        target.getActionMap().put(release, action(() -> {
            heldMoves.remove(keyCode);
            heldActions.remove(keyCode);
        }));
    }

    /** S = mulai di homescreen / gerak bawah di game; Q = keluar di homescreen / detonate di game. */
    private void bindMenuAware(JComponent target, int keyCode, GameAction inGame, Runnable inMenu) {
        String name = "menu-" + inGame.name();
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyCode, 0), name);
        target.getActionMap().put(name, action(() -> {
            if (engine.getState() == GameState.MENU) {
                inMenu.run();
            } else {
                engine.submit(inGame);
            }
        }));
    }

    /** Di layar game over: Q = keluar. Di dalam game: Q = detonate. Di menu: Q = keluar. */
    private void bindQuitOrDetonate(JComponent target) {
        String name = "quit-or-detonate";
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_Q, 0), name);
        target.getActionMap().put(name, action(() -> {
            GameState state = engine.getState();
            if (state == GameState.MENU || state == GameState.LOSE) {
                quit();
            } else {
                engine.submit(GameAction.DETONATE);
            }
        }));
    }

    private void quit() {
        engine.shutdown();
        frame.dispose();
    }

    private static Action action(Runnable runnable) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                runnable.run();
            }
        };
    }

    private void loadAssets() {
        for (Map.Entry<Character, String> entry : ASSET_FILES.entrySet()) {
            BufferedImage image = load(entry.getValue());
            if (image != null) {
                images.put(entry.getKey(), image);
            }
        }
        if (!images.containsKey('H')) {
            BufferedImage hatchling = load("hatcling.png"); // nama file saat ini
            if (hatchling != null) {
                images.put('H', hatchling);
            }
        }
        addPlayerFrame(load("player Sprite.png"));
        addPlayerFrame(load("player Sprite-1.png"));
        playerRed = load("player_red.png");
        homeScreen = load("homescreen.png");
        gameOver = load("game_over.png");
        bossNormal = load("mantis_normal.png");
        bossVulnerable = load("mantis_vulnerable.png");
        exitClosed = load("tile_exit_closed.png");
        exitOpen = load("tile_exit_open.png");
        heartIcon = load("ui_heart.png");
        clockIcon = load("ui_clock.png");
    }

    private void addPlayerFrame(BufferedImage image) {
        if (image != null) {
            playerFrames.add(image);
        }
    }

    private static BufferedImage load(String filename) {
        try (InputStream stream = GuiView.class.getResourceAsStream("/assets/" + filename)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException ignored) {
            return null;
        }
    }

    @Override
    public void render(GameSnapshot gameSnapshot) {
        // Game-loop hanya mengirim snapshot immutable; rendering/tween berjalan di EDT.
        this.pendingSnapshot = gameSnapshot;
    }

    @Override
    public void showMessage(String message) {
        this.notice = message == null ? "" : message;
        panel.repaint();
    }

    private final class MapPanel extends JPanel {

        MapPanel() {
            setBackground(new Color(18, 22, 30));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            GameSnapshot snap = snapshot;
            if (snap == null) {
                drawCentered(g, "Memuat...", getWidth() / 2, getHeight() / 2);
                g.dispose();
                return;
            }
            if (snap.state() == GameState.MENU) {
                drawMenu(g, snap);
                g.dispose();
                return;
            }
            drawGame(g, snap);
            g.dispose();
        }

        private void drawMenu(Graphics2D g, GameSnapshot snap) {
            if (homeScreen != null) {
                g.drawImage(homeScreen, 0, 0, getWidth(), getHeight(), null);
                if (!notice.isBlank()) {
                    g.setColor(new Color(255, 210, 120));
                    g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
                    g.drawString(notice, 20, getHeight() - 20);
                }
                return;
            }
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 28));
            drawCentered(g, "NANGOR BLAST", getWidth() / 2, 120);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
            drawCentered(g, "Tekan S untuk mulai | Q untuk keluar", getWidth() / 2, 170);
            drawCentered(g, "WASD/panah gerak | B bomb | 1/2/3 pilih | Q detonate | P pause",
                    getWidth() / 2, 200);
            drawCentered(g, "R restart | M menu | ESC keluar", getWidth() / 2, 224);
            if (snap.score() > 0) {
                drawCentered(g, "Score akhir: " + snap.score(), getWidth() / 2, 260);
            }
        }

        private void drawGame(Graphics2D g, GameSnapshot snap) {
            if (snap.state() == GameState.LOSE && gameOver != null) {
                g.drawImage(gameOver, 0, 0, getWidth(), getHeight(), null);
                return;
            }
            int rows = snap.map().size();
            int cols = rows == 0 ? 0 : snap.map().get(0).length();
            if (rows == 0 || cols == 0) {
                drawCentered(g, "Map kosong", getWidth() / 2, getHeight() / 2);
                return;
            }

            bossVulnerableNow = snap.bossVulnerable();
            exitOpenNow = snap.bossHealth() == 0 && snap.enemiesLeft() == 0;
            playerInvulnerableNow = snap.playerInvulnerable();

            int hudHeight = 150;
            int tile = Math.max(8, Math.min((getWidth() - 40) / cols,
                    (getHeight() - hudHeight - 30) / rows));
            int mapWidth = tile * cols;
            int mapHeight = tile * rows;
            int originX = (getWidth() - mapWidth) / 2;
            int originY = 20;

            List<ActorAnimator.Frame> actors = animator.frames(System.nanoTime());
            Set<Position> actorTargets = new HashSet<>();
            for (ActorAnimator.Frame actor : actors) actorTargets.add(actor.target());
            for (int row = 0; row < rows; row++) {
                String line = snap.map().get(row);
                for (int col = 0; col < line.length(); col++) {
                    char terrain = terrainAt(snap, row, col);
                    char symbol = actorTargets.contains(new Position(row, col)) ? terrain : line.charAt(col);
                    drawCell(g, symbol, terrain, originX + col * tile, originY + row * tile, tile);
                }
            }
            // Gambar sprite di koordinat pixel antara tile. Seluruh collision
            // dan efek ledakan tetap ditentukan posisi grid pada GameEngine.
            for (ActorAnimator.Frame actor : actors) {
                int x = originX + (int) Math.round(actor.col() * tile);
                int y = originY + (int) Math.round(actor.row() * tile);
                drawGlyph(g, actor.symbol(), x, y, tile);
            }

            int hudY = originY + mapHeight + 22;
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
            g.setColor(Color.WHITE);
            int x = 20;
            if (heartIcon != null) {
                g.drawImage(heartIcon, x, hudY - 13, 16, 16, null);
                x += 20;
            }
            g.drawString("x" + snap.lives(), x, hudY);
            x += 46;
            if (clockIcon != null) {
                g.drawImage(clockIcon, x, hudY - 13, 16, 16, null);
                x += 20;
            }
            g.drawString(snap.secondsLeft() + " dtk", x, hudY);
            x += 84;
            g.drawString(String.format("| Score: %d | Bomb: %s%s", snap.score(),
                    snap.selectedBomb(), snap.remoteUnlocked() ? " (remote siap)" : ""), x, hudY);

            hudY += 20;
            String boss = snap.bossHealth() > 0
                    ? String.format("Boss: %d/%d HP%s", snap.bossHealth(), snap.bossMaxHealth(),
                            snap.bossVulnerable() ? " (RENTAN - serang!)" : " (tidak rentan)")
                    : "Boss: kalah";
            g.drawString(boss + " | Musuh tersisa: " + snap.enemiesLeft(), 20, hudY);
            hudY += 20;
            g.drawString(snap.remoteUnlocked()
                    ? "Remote: siap -> 3 pilih, B pasang, Q ledakkan"
                    : "Remote: belum ada -> ambil 'r' dulu", 20, hudY);
            hudY += 20;
            g.setColor(new Color(150, 170, 200));
            g.drawString("@ kamu | E patrol | C chase | H hatchling | B boss | D block | I es | X pintu",
                    20, hudY);
            hudY += 18;
            g.drawString("1/2/3 bomb | * ledakan | + f s r h power-up | ! telegraph | ~ scythe | ^ slam",
                    20, hudY);
            hudY += 18;
            g.drawString("WASD gerak | B bomb | 1/2/3 pilih | Q detonate | P pause | R restart | M menu",
                    20, hudY);

            if (!snap.message().isBlank()) {
                g.setColor(new Color(180, 220, 180));
                g.drawString(snap.message(), 20, hudY + 20);
            }
            if (!notice.isBlank()) {
                g.setColor(new Color(255, 190, 120));
                g.drawString(notice, 20, hudY + 40);
            }
            g.setColor(Color.WHITE);
            switch (snap.state()) {
                case PAUSED -> drawCentered(g, "-- PAUSE -- (P lanjut, R restart, M menu)",
                        getWidth() / 2, originY + mapHeight / 2);
                case WIN -> drawCentered(g, "MENANG! Score akhir: " + snap.score(),
                        getWidth() / 2, originY + mapHeight / 2);
                case LOSE -> drawCentered(g, "KALAH - " + snap.message(),
                        getWidth() / 2, originY + mapHeight / 2);
                default -> { }
            }
        }

        private void drawCell(Graphics2D g, char symbol, char terrain,
                int x, int y, int tile) {
            // Terrain (lantai/es/pintu/block) selalu di bawah sprite transparan.
            drawGlyph(g, terrain, x, y, tile);
            if (symbol != terrain) {
                drawGlyph(g, symbol, x, y, tile);
            }
        }

        private char terrainAt(GameSnapshot snap, int row, int col) {
            if (row < snap.terrain().size()) {
                String line = snap.terrain().get(row);
                if (col < line.length()) {
                    return line.charAt(col);
                }
            }
            return '.';
        }

        private void drawGlyph(Graphics2D g, char symbol, int x, int y, int tile) {
            BufferedImage image = imageFor(symbol);
            if (image != null) {
                g.drawImage(image, x, y, tile, tile, null);
                return;
            }
            g.setColor(colorFor(symbol));
            g.fillRect(x, y, tile, tile);
            g.setColor(new Color(0, 0, 0, 90));
            g.drawRect(x, y, tile, tile);
            if (tile >= 12) {
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(10, tile / 2)));
                FontMetrics metrics = g.getFontMetrics();
                String text = String.valueOf(symbol);
                g.drawString(text,
                        x + (tile - metrics.stringWidth(text)) / 2,
                        y + (tile - metrics.getHeight()) / 2 + metrics.getAscent());
            }
        }

        private BufferedImage imageFor(char symbol) {
            return switch (symbol) {
                case '@' -> playerInvulnerableNow && playerRed != null
                        ? playerRed
                        : playerFrames.isEmpty() ? null
                        : playerFrames.get(animationFrame % playerFrames.size());
                case 'B' -> bossVulnerableNow ? bossVulnerable : bossNormal;
                case 'X' -> exitOpenNow ? exitOpen : exitClosed;
                default -> images.get(symbol);
            };
        }

        private Color colorFor(char symbol) {
            return switch (symbol) {
                case '#' -> new Color(60, 66, 80);
                case 'I' -> new Color(120, 190, 230);
                case 'D' -> new Color(150, 105, 60);
                case 'X' -> new Color(80, 200, 120);
                case '@' -> new Color(240, 210, 60);
                case 'E', 'C' -> new Color(210, 80, 80);
                case 'H' -> new Color(230, 130, 70);
                case 'B' -> new Color(170, 70, 200);
                case '*', '~', '^' -> new Color(255, 130, 40);
                case '!' -> new Color(255, 230, 80);
                case 'r' -> new Color(180, 180, 255);
                case '1', '2', '3' -> new Color(40, 40, 40);
                default -> new Color(30, 34, 42);
            };
        }

        private void drawCentered(Graphics2D g, String text, int centerX, int centerY) {
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(text, centerX - metrics.stringWidth(text) / 2, centerY);
        }
    }
}
