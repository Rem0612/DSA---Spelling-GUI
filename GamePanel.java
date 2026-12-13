// ===== GamePanel.java =====
// =====================================================================================
// GamePanel.java - the PLAY tab (view) and its listener (control).
//   Swing: JPanel, JLabel, JTextField, JButton, JRadioButton, ButtonGroup, JOptionPane
//   AWT  : layout managers, Color, Font, Dimension, KeyEvent, MouseEvent, ActionEvent
//   SKIP -> queue (Module 1 L2)   UNDO -> stack + deque (Module 1 L2)
//   A finished round saves its score to the Database for the leaderboard.
// =====================================================================================
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/** View: builds the screen, shows what the model says, and runs the countdown. */
public class GamePanel extends JPanel {

    private static final int TIME_LIMIT_MS = 30000;
    private static final int TICK_MS = 100;
    private static final Color BOX_COLOR = new Color(0xF1EFE7);
    private static final Color GOOD = new Color(0x1E7B34);
    private static final Color BAD = new Color(0xB3261E);
    private static final Color NEUTRAL = new Color(0x2F6DB5);

    private final GameModel model;
    private final Database database;
    private final Account account;
    private final LetterTilesPanel tiles = new LetterTilesPanel();
    private final TimerBarPanel timerBar = new TimerBarPanel();
    private final JLabel queueLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel clueLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel hintLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField answerField = new JTextField();
    private final JLabel feedbackLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel correctLabel = makeBox(22);
    private final JLabel incorrectLabel = makeBox(22);
    private final JLabel pointsLabel = makeBox(22);
    private final Timer timer;
    private int timeLeft = TIME_LIMIT_MS;

    public GamePanel(GameModel model, Database database, Account account) {
        this.model = model;
        this.database = database;
        this.account = account;
        GameListener listener = new GameListener(this);
        setLayout(new BorderLayout(10, 12));
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(buildTopArea(listener), BorderLayout.NORTH);
        add(buildOptionsRow(listener), BorderLayout.CENTER);
        feedbackLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        add(feedbackLabel, BorderLayout.SOUTH);

        // click the tiles to shuffle them
        tiles.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                reshuffle();
            }
        });
        // Escape clears the answer box
        answerField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    answerField.setText("");
                }
            }
        });

        timer = new Timer(TICK_MS, e -> tick());
        showWord();
        updateScore();
    }

    // ---------- building the view ----------

    private static JLabel makeBox(int fontSize) {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setOpaque(true);                       // labels are transparent by default
        label.setBackground(BOX_COLOR);
        label.setBorder(new LineBorder(Color.DARK_GRAY));
        label.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        return label;
    }

    private JPanel buildTopArea(GameListener listener) {
        queueLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        queueLabel.setForeground(Color.DARK_GRAY);
        clueLabel.setFont(new Font("SansSerif", Font.ITALIC, 22));
        hintLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
        answerField.setFont(new Font("SansSerif", Font.BOLD, 26));
        answerField.setHorizontalAlignment(SwingConstants.CENTER);
        answerField.setActionCommand("submit");      // pressing Enter submits
        answerField.addActionListener(listener);

        JPanel middle = new JPanel(new BorderLayout(0, 6));
        middle.add(tiles, BorderLayout.CENTER);
        middle.add(timerBar, BorderLayout.SOUTH);

        JPanel answerRow = new JPanel(new BorderLayout(10, 0));
        JLabel prompt = new JLabel("Your answer:");
        prompt.setFont(new Font("SansSerif", Font.PLAIN, 20));
        answerRow.add(prompt, BorderLayout.WEST);
        answerRow.add(answerField, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(2, 1, 0, 6));
        bottom.add(hintLabel);
        bottom.add(answerRow);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 2));
        header.add(queueLabel);
        header.add(clueLabel);
        top.add(header, BorderLayout.NORTH);
        top.add(middle, BorderLayout.CENTER);
        top.add(bottom, BorderLayout.SOUTH);
        return top;
    }

    private JPanel buildOptionsRow(GameListener listener) {
        JPanel row = new JPanel(new GridLayout(1, 3, 20, 0));
        row.add(buildChoicePanel("Category:", WordBank.CATEGORIES, "cat:", listener));
        row.add(buildChoicePanel("Level:", WordBank.LEVEL_NAMES, "level:", listener));
        row.add(buildRightPanel(listener));
        return row;
    }

    private JPanel buildChoicePanel(String title, String[] names, String prefix,
                                    GameListener listener) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.PLAIN, 22));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heading);

        ButtonGroup group = new ButtonGroup();       // only one choice at a time
        for (int i = 0; i < names.length; i++) {
            JRadioButton button = new JRadioButton(names[i]);
            button.setFont(new Font("SansSerif", Font.PLAIN, 18));
            button.setActionCommand(prefix + i);
            button.addActionListener(listener);
            button.setSelected(i == 0);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            group.add(button);
            panel.add(button);
        }
        return panel;
    }

    private JPanel buildRightPanel(GameListener listener) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 6));
        buttons.add(makeButton("SUBMIT", "submit", listener));
        buttons.add(makeButton("HINT", "hint", listener));
        buttons.add(makeButton("SKIP", "skip", listener));
        buttons.add(makeButton("UNDO", "undo", listener));
        panel.add(buttons, BorderLayout.NORTH);

        JPanel scoreBlock = new JPanel(new BorderLayout(0, 5));
        JLabel heading = new JLabel("Score:");
        heading.setFont(new Font("SansSerif", Font.PLAIN, 22));
        scoreBlock.add(heading, BorderLayout.NORTH);

        JPanel boxes = new JPanel(new GridLayout(1, 3, 8, 0));
        boxes.add(captionOver("Correct", correctLabel));
        boxes.add(captionOver("Incorrect", incorrectLabel));
        boxes.add(captionOver("Points", pointsLabel));
        scoreBlock.add(boxes, BorderLayout.CENTER);

        panel.add(scoreBlock, BorderLayout.CENTER);
        return panel;
    }

    private JButton makeButton(String text, String command, GameListener listener) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 18));
        button.setActionCommand(command);
        button.addActionListener(listener);
        return button;
    }

    private JPanel captionOver(String caption, JLabel box) {
        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.add(new JLabel(caption), BorderLayout.NORTH);
        panel.add(box, BorderLayout.CENTER);
        return panel;
    }

    // ---------- showing the model ----------

    private void showWord() {
        tiles.setLetters(model.getScrambled());
        clueLabel.setText("Clue: " + model.getClue());
        hintLabel.setText("Hint: " + model.getHintDisplay());
        String round = model.isPracticeRound() ? "PRACTICE ROUND" : "Round " + model.getRoundNumber();
        queueLabel.setText(round + "  |  Word " + model.getWordNumber() + " of " + model.getRoundSize()
                         + "  |  Next up: " + model.peekNextInfo() + "  |  Round points: " + model.getRoundPoints());
        answerField.setText("");
        timeLeft = TIME_LIMIT_MS;
        timerBar.setFraction(1.0);
        timer.restart();
        answerField.requestFocusInWindow();
    }

    private void updateScore() {
        correctLabel.setText(String.valueOf(model.getCorrect()));
        incorrectLabel.setText(String.valueOf(model.getIncorrect()));
        pointsLabel.setText(String.valueOf(model.getTotalPoints()));
    }

    private void showFeedback(String text, Color color) {
        feedbackLabel.setText(text);
        feedbackLabel.setForeground(color);
    }

    // ---------- methods the listener calls ----------

    public void selectCategory(int index) {
        model.setCategory(WordBank.CATEGORIES[index]);
        newQuestion();
    }

    public void selectLevel(int index) {
        model.setLevel(index + 1);
        newQuestion();
    }

    /** The model already started a new round (queue refilled); just show it. */
    private void newQuestion() {
        showFeedback(" ", Color.BLACK);
        showWord();
    }

    public void showHint() {
        model.revealHint();
        hintLabel.setText("Hint: " + model.getHintDisplay());
        answerField.requestFocusInWindow();
    }

    private void reshuffle() {
        model.reshuffle();
        tiles.setLetters(model.getScrambled());
    }

    public void submitAnswer() {
        String guess = answerField.getText().trim();
        if (guess.isEmpty()) {
            showFeedback("Type your answer first.", BAD);
            return;
        }
        String word = model.getAnswer();
        AnswerRecord record = model.submit(guess, timeLeft / 1000);
        if (record.correct()) {
            showFeedback("Correct! " + word + "  (+" + record.points() + " points)", GOOD);
        } else {
            showFeedback("Not quite. The word was " + word, BAD);
        }
        finishWord();
    }

    /** SKIP: the word goes to the back of the round's queue and comes back later. */
    public void skipWord() {
        if (model.skip()) {
            showFeedback("Skipped - that word will come back at the end of the round.", NEUTRAL);
            showWord();
        } else {
            showFeedback("This is the last word of the round - it cannot be skipped.", BAD);
        }
    }

    /** UNDO: pops the most recent answer off the stack and shows that word again. */
    public void undoAnswer() {
        AnswerRecord undone = model.undo();
        if (undone == null) {
            showFeedback("Nothing to undo in this round.", BAD);
            return;
        }
        updateScore();
        showFeedback("Undid your answer for \"" + undone.entry().word() + "\" - try it again.", NEUTRAL);
        showWord();
    }

    /** PRACTICE: a round made of the words that are in the Set difference "missed - correct". */
    public boolean startPractice() {
        if (!model.startPractice()) {
            return false;
        }
        showFeedback("Practice round: words you missed and have not answered correctly yet.", NEUTRAL);
        showWord();
        return true;
    }

    /** Called when the player leaves the Play tab so the countdown does not keep running. */
    public void pauseTimer() {
        timer.stop();
    }

    public void resumeTimer() {
        timer.start();
    }

    // ---------- the countdown ----------

    private void tick() {
        timeLeft -= TICK_MS;
        timerBar.setFraction((double) timeLeft / TIME_LIMIT_MS);
        if (timeLeft <= 0) {
            timeUp();
        }
    }

    private void timeUp() {
        model.timeout();
        showFeedback("Time's up! The word was " + model.getAnswer(), BAD);
        finishWord();
    }

    private void finishWord() {
        updateScore();
        if (model.isRoundOver()) {
            showRoundSummary();
        }
        model.nextWord();
        showWord();
    }

    private void showRoundSummary() {
        timer.stop();                                // pause while the dialog is open
        String message = model.roundSummary();
        if (model.isPracticeRound()) {
            message += "\n(Practice rounds are not added to the leaderboard.)";
        } else {
            message += "\n" + saveRoundScore();
        }
        JOptionPane.showMessageDialog(this, message, "Round summary", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Stores the finished round in the database so it appears on the leaderboard. */
    private String saveRoundScore() {
        ScoreEntry entry = new ScoreEntry(account.username(), model.getCategory(), model.getLevel(),
                model.getRoundPoints(), model.getRoundCorrectCount(), model.getRoundSize(), System.currentTimeMillis());
        try {
            database.addScore(entry);
            return "Your score was saved to the leaderboard.";
        } catch (RuntimeException e) {
            return "Could not save your score: " + e.getMessage();
        }
    }
}

/** Control: turns user actions into calls on the panel. */
class GameListener implements ActionListener {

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
        } else if (cmd.equals("skip")) {
            panel.skipWord();
        } else if (cmd.equals("undo")) {
            panel.undoAnswer();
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
