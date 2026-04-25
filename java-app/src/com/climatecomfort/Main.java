package com.climatecomfort;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Application entry point. */
public class Main {
    public static void main(String[] args) {

        // try to make app look like the system (Windows/Mac style)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // if it fails, just use default look
        }

        // start GUI on the correct Swing thread
        SwingUtilities.invokeLater(() ->
                new ClimateComfortFrame().setVisible(true)
        );
    }
}