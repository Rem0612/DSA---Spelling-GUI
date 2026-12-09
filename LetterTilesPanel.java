package com.spellinggui;

import java.awt.*;
import javax.swing.JPanel;

/** Custom-painted panel that draws the scrambled letters as tiles (AWT Graphics2D). */
public class LetterTilesPanel extends JPanel {

    private String letters = "";

    public LetterTilesPanel() {
        setPreferredSize(new Dimension(720, 90));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Click to shuffle the letters");
    }

    public void setLetters(String letters) {
        this.letters = letters;
        repaint();                                   // ask Swing to redraw
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);                     // clear the old drawing first
        if (letters.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

        int n = letters.length();
        int gap = 8;
        int size = Math.min(70, (getWidth() - gap * (n + 1)) / n);
        int startX = (getWidth() - (n * size + (n - 1) * gap)) / 2;
        int y = (getHeight() - size) / 2;

        g2.setFont(new Font("SansSerif", Font.BOLD, size * 3 / 5));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < n; i++) {
            int x = startX + i * (size + gap);
            g2.setColor(new Color(0, 0, 0, 40));                      // shadow
            g2.fillRoundRect(x + 3, y + 3, size, size, 14, 14);
            g2.setColor(new Color(0xFFD54F));                         // tile
            g2.fillRoundRect(x, y, size, size, 14, 14);
            g2.setColor(new Color(0x5D4037));                         // border and letter
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x, y, size, size, 14, 14);

            String letter = String.valueOf(letters.charAt(i));
            int textX = x + (size - fm.stringWidth(letter)) / 2;
            int textY = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(letter, textX, textY);
        }
        g2.dispose();
    }
}
