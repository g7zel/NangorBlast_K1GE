package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import javax.swing.SwingUtilities;
import nangorblast.core.GameEngine;
import nangorblast.core.GameState;
import nangorblast.util.Position;
import org.junit.jupiter.api.Test;

class GuiInputRenderTest {
    @Test void heldDirectionMovesAcrossMultipleTilesAndPanelRendersOffscreen() throws Exception {
        GuiView[] holder = new GuiView[1];
        SwingUtilities.invokeAndWait(() -> holder[0] = new GuiView());
        GuiView gui = holder[0];
        GameEngine engine = new GameEngine(gui, Path.of("config/maps/white_glacier.txt"));
        try {
            SwingUtilities.invokeAndWait(() -> {
                gui.bind(engine);
                gui.component().setSize(980, 760);
            });
            engine.start();
            await(gui, () -> engine.getState() == GameState.PLAYING);
            // Satu press, tanpa mengandalkan auto-repeat dari sistem operasi.
            SwingUtilities.invokeAndWait(() -> key(gui, KeyEvent.VK_S, true));
            await(gui, () -> engine.getSnapshot().actors().stream().anyMatch(a ->
                    a.symbol() == '@' && a.position().equals(new Position(3, 1))));
            SwingUtilities.invokeAndWait(() -> {
                key(gui, KeyEvent.VK_S, false);
                gui.updateFrame();
                BufferedImage frame = new BufferedImage(980, 760, BufferedImage.TYPE_INT_RGB);
                var graphics = frame.createGraphics();
                try { gui.component().paint(graphics); }
                finally { graphics.dispose(); }
                // Lantai/tembok/HUD benar-benar digambar dengan warna berbeda.
                assertNotEquals(frame.getRGB(10, 10), frame.getRGB(100, 35));
            });
            assertTrue(engine.getSnapshot().remoteUnlocked());
        } finally {
            engine.shutdown();
        }
    }

    private static void key(GuiView gui, int code, boolean pressed) {
        var action = gui.component().getActionMap().get((pressed ? "press-" : "release-") + code);
        assertNotNull(action);
        action.actionPerformed(new ActionEvent(gui.component(), ActionEvent.ACTION_PERFORMED, ""));
    }

    private static void await(GuiView gui, BooleanSupplier predicate) throws Exception {
        long deadline = System.nanoTime() + 3_000_000_000L;
        while (System.nanoTime() < deadline) {
            SwingUtilities.invokeAndWait(gui::updateFrame);
            if (predicate.getAsBoolean()) {
                // Sinkronkan snapshot GUI sebelum menekan tombol.
                SwingUtilities.invokeAndWait(gui::updateFrame);
                return;
            }
            Thread.sleep(16);
        }
        fail("Timed out while testing GUI input");
    }
}
