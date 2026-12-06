package model;

import view.NeonScreen;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Template Method: NeonScreen fixes the order of painting and of the show/hide lifecycle. */
class NeonScreenTest {

    /** A test screen that records which hooks the template calls, and in which order. */
    private static final class RecordingScreen extends NeonScreen {
        private static final long serialVersionUID = 1L;
        final List<String> calls = new CopyOnWriteArrayList<>();
        final AtomicInteger ticks = new AtomicInteger();

        RecordingScreen() { super(10, 0.04f); }   // fast clock so the test is quick

        @Override protected void paintBackground(Graphics2D g2) { calls.add("background"); }
        @Override protected void paintExtras(Graphics2D g2) { calls.add("extras"); }
        @Override protected void onTick() { ticks.incrementAndGet(); }
        @Override protected void onShown() { calls.add("shown"); }
        @Override protected void onHidden() { calls.add("hidden"); }
    }

    /** A screen that fills in no hooks at all. */
    private static final class PlainScreen extends NeonScreen {
        private static final long serialVersionUID = 1L;
    }

    @Test @DisplayName("The template methods are final, so a screen cannot change or skip a step")
    void templateMethodsAreFinal() throws Exception {
        assertTrue(Modifier.isFinal(NeonScreen.class.getDeclaredMethod("paintComponent", Graphics.class).getModifiers()));
        assertTrue(Modifier.isFinal(NeonScreen.class.getDeclaredMethod("addNotify").getModifiers()));
        assertTrue(Modifier.isFinal(NeonScreen.class.getDeclaredMethod("removeNotify").getModifiers()));
        assertTrue(Modifier.isAbstract(NeonScreen.class.getModifiers()));
    }

    @Test @DisplayName("Painting calls the hooks in a fixed order: background first, then extras")
    void paintCallsHooksInOrder() {
        RecordingScreen screen = new RecordingScreen();
        screen.setSize(200, 120);
        BufferedImage image = new BufferedImage(200, 120, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        screen.paint(g);
        g.dispose();
        assertEquals(List.of("background", "extras"), screen.calls);
    }

    @Test @DisplayName("A screen with no hooks still gets the animated neon background")
    void defaultBackgroundIsPainted() {
        PlainScreen screen = new PlainScreen();
        screen.setSize(200, 120);
        BufferedImage image = new BufferedImage(200, 120, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        screen.paint(g);
        g.dispose();
        int alpha = image.getRGB(100, 60) >>> 24;
        assertTrue(alpha > 0, "the backdrop should be drawn in the middle of the screen");
    }

    @Test @DisplayName("Showing starts the clock and calls onShown; hiding stops it and calls onHidden")
    void lifecycleStartsAndStopsTheClock() throws Exception {
        RecordingScreen screen = new RecordingScreen();
        screen.addNotify();
        assertEquals(List.of("shown"), screen.calls);
        for (int i = 0; i < 100 && screen.ticks.get() == 0; i++) Thread.sleep(10);
        assertTrue(screen.ticks.get() > 0, "onTick should run while the screen is shown");

        screen.removeNotify();
        assertEquals(List.of("shown", "hidden"), screen.calls);
        Thread.sleep(50);                      // let a tick that was already queued finish
        int ticksAfterHide = screen.ticks.get();
        Thread.sleep(150);
        assertEquals(ticksAfterHide, screen.ticks.get(), "the clock must stop when the screen is hidden");
    }
}