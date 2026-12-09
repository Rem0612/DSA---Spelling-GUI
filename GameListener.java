package com.spellinggui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/** Control: turns user actions into calls on the panel. */
public class GameListener implements ActionListener {

    private final GamePanel panel;

    public GameListener(GamePanel panel) {
        this.panel = panel;
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        String cmd = evt.getActionCommand();
        if (cmd.equals("submit")) {
            panel.submitAnswer();
        } else if (cmd.equals("hint")) {
            panel.showHint();
        } else if (cmd.startsWith("cat:")) {
            panel.selectCategory(index(cmd));
        } else if (cmd.startsWith("level:")) {
            panel.selectLevel(index(cmd));
        }
    }

    /** Number after the colon in a command such as "cat:2". */
    private static int index(String cmd) {
        return Integer.parseInt(cmd.substring(cmd.indexOf(':') + 1));
    }
}
