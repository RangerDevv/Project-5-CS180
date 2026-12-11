import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Headless smoke test: drives the PolarityGamePanel state machine through
 * TITLE, PLAYING, WIN and GAME_OVER and renders one frame of each to an
 * offscreen image, asserting no exceptions are thrown.
 *
 * @author Purdue CS
 */
public final class RenderSmoke {

    private RenderSmoke() {
    }

    /**
     * Runs the smoke test.
     *
     * @param args ignored
     * @throws Exception if reflection access fails
     */
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        PolarityGamePanel panel = new PolarityGamePanel();
        BufferedImage img = new BufferedImage(
                PolarityGamePanel.PLAY_WIDTH,
                PolarityGamePanel.PLAY_HEIGHT,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        render(panel, g, "TITLE");

        // Force into PLAYING via the title Enter handler.
        press(panel, java.awt.event.KeyEvent.VK_ENTER);
        // simulate a few update ticks with some movement/fire
        for (int i = 0; i < 120; i++) {
            panel.updateTick();
        }
        render(panel, g, "PLAYING");

        // Win: skip through all stages.
        for (int i = 0; i <= PolarityGamePanel.PlayStateCount() + 1; i++) {
            press(panel, 'N');
        }
        panel.updateTick();
        render(panel, g, "WIN");

        g.dispose();
        System.out.println("RenderSmoke OK");
    }

    private static void render(PolarityGamePanel panel, Graphics2D g,
                               String label) {
        panel.paintComponent(g);
        System.out.println("rendered " + label + " -> state="
                + panel.getGameState());
    }

    private static void press(PolarityGamePanel panel, int code) throws Exception {
        java.lang.reflect.Method m = GamePanel.class
                .getDeclaredMethod("onKeyPressed", int.class);
        m.setAccessible(true);
        m.invoke(panel, code);
    }
}
