package com.spellinggui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Driver: creates the window and shows it. */
public class SpellingGame {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Spelling and Vocabulary Game");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.getContentPane().add(new GamePanel());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
