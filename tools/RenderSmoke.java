import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;

/** Headless-ish smoke test: renders menu and gameplay frames to PNGs. */
public class RenderSmoke {
    public static void main(String[] args) throws Exception {
        new File("build_out").mkdirs();
        SwingUtilities.invokeAndWait(() -> {
            try {
                PolarityGamePanel panel = new PolarityGamePanel();
                JFrame f = new JFrame();
                f.add(panel);
                f.pack();
                f.setVisible(true);

                // Frame 1: menu screen.
                render(panel, "smoke_menu.png");

                // Enter menu -> START GAME (option 0 selected by default).
                panel.getKeyListeners()[0].keyPressed(
                        new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0,
                                KeyEvent.VK_ENTER, '\n'));
                // Simulate some gameplay updates + draws.
                for (int i = 0; i < 200; i++) {
                    if (i == 0) {
                        // hold SPACE so the player fires during updates
                        panel.getKeyListeners()[0].keyPressed(
                                new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0,
                                        KeyEvent.VK_SPACE, ' '));
                    }
                    panel.update();
                }
                render(panel, "smoke_game.png");

                f.dispose();
            } catch (Exception e) {
                e.printStackTrace();
                System.exit(1);
            }
        });
        System.out.println("SMOKE OK");
        System.exit(0);
    }

    private static void render(JComponent c, String path) throws Exception {
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        c.paint(g);
        g.dispose();
        ImageIO.write(img, "png", new File("build_out/" + path));
    }
}
