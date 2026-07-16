package main;

import gui.MainWindow;

import javax.swing.*;

/**
 * Application entry point.
 *
 * Responsibilities (per the project spec):
 *  - apply a native look and feel
 *  - start the Swing GUI on the Event Dispatch Thread
 *  - handle any startup errors gracefully instead of crashing with a stack trace
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Not fatal - fall back to the default cross-platform look and feel.
            System.err.println("Could not apply system look and feel: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            try {
                new MainWindow().setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                        null,
                        "The application failed to start:\n" + e.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
