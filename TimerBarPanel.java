package com.spellinggui;

import java.awt.*;
import javax.swing.JPanel;

/** A thin bar that shrinks as time runs out; its color shows how urgent it is. */
public class TimerBarPanel extends JPanel {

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
