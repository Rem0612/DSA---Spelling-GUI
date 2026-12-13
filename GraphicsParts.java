// ===== GraphicsParts.java =====
// =====================================================================================
// GraphicsParts.java - the custom-painted components of the Play tab (AWT Graphics2D).
//   LetterTilesPanel  the scrambled letters drawn as tiles        (Play tab)
//   TimerBarPanel     the shrinking countdown bar                  (Play tab)
//   Ui                small Swing helpers shared by the tabs
// Rules used by all of them: override paintComponent, call super.paintComponent(g) first,
// never call paintComponent yourself - call repaint() instead.
// =====================================================================================
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** Custom-painted panel that draws the scrambled letters as tiles (AWT Graphics2D). */
class LetterTilesPanel extends JPanel {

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

/** A thin bar that shrinks as time runs out; its color shows how urgent it is. */
class TimerBarPanel extends JPanel {

    private double fraction = 1.0;                   // 1.0 = full, 0.0 = empty

    public TimerBarPanel() {
        setPreferredSize(new Dimension(720, 18));
    }

    public void setFraction(double fraction) {
        this.fraction = Math.max(0.0, Math.min(1.0, fraction));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        g2.setColor(new Color(0xE0E0E0));                              // track
        g2.fillRoundRect(0, 0, w, h, h, h);

        Color color = new Color(0x2E9E4F);                             // green
        if (fraction <= 0.2) {
            color = new Color(0xD03030);                               // red
        } else if (fraction <= 0.5) {
            color = new Color(0xF0A020);                               // orange
        }
        g2.setColor(color);
        g2.fillRoundRect(0, 0, (int) (w * fraction), h, h, h);
        g2.dispose();
    }
}

/** Small helpers shared by the tab panels (Swing component factories). */
class Ui {
    static JTextArea readOnlyArea(int rows, int cols) {
        JTextArea area = new JTextArea(rows, cols);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setBackground(new Color(0xF7F5F0));
        return area;
    }

    static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        return label;
    }

    static JButton button(String text, ActionListener listener) {
        JButton button = new JButton(text);
        button.addActionListener(listener);
        return button;
    }
}
