import javax.swing.*;
import java.awt.*;

/**
 * Main class
 * Creates the SwingUtilities invoke later
 * Initializes the GamePanel object and adds sprites
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public class Main {

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel
     * Adds sprites to the GamePanel
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("POLARITY - Shoot! Dodge! Get Hit!");

            // Initialize the polarity game panel (drives the GameModel).
            PolarityGamePanel panel = new PolarityGamePanel();

            // Size the frame to the panel's preferred 600x800 playfield.
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.pack();
            frame.setVisible(true);

            // Ensure keyboard focus so input is captured immediately.
            panel.requestFocusInWindow();

            // Start the game loop after the frame is visible
            panel.startGameLoop();
        });
    }
}
