package com.spellinggui;

import java.awt.*;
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
    private static final int WORDS_PER_ROUND = 10;
    private static final Color BOX_COLOR = new Color(0xF1EFE7);
    private static final Color GOOD = new Color(0x1E7B34);
    private static final Color BAD = new Color(0xB3261E);

    private final GameModel model = new GameModel();
    private final LetterTilesPanel tiles = new LetterTilesPanel();
    private final TimerBarPanel timerBar = new TimerBarPanel();
    private final JLabel clueLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel hintLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField answerField = new JTextField();
    private final JLabel feedbackLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel correctLabel = makeBox(28);
    private final JLabel incorrectLabel = makeBox(28);
    private final Timer timer;
    private int timeLeft = TIME_LIMIT_MS;
    private int wordsThisRound = 0;

    public GamePanel() {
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
        top.add(clueLabel, BorderLayout.NORTH);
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
        JPanel panel = new JPanel(new BorderLayout(0, 15));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.add(makeButton("SUBMIT", "submit", listener));
        buttons.add(makeButton("HINT", "hint", listener));
        panel.add(buttons, BorderLayout.NORTH);

        JPanel scoreBlock = new JPanel(new BorderLayout(0, 5));
        JLabel heading = new JLabel("Score:");
        heading.setFont(new Font("SansSerif", Font.PLAIN, 22));
        scoreBlock.add(heading, BorderLayout.NORTH);

        JPanel boxes = new JPanel(new GridLayout(1, 2, 10, 0));
        boxes.add(captionOver("Correct", correctLabel));
        boxes.add(captionOver("Incorrect", incorrectLabel));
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
        answerField.setText("");
        timeLeft = TIME_LIMIT_MS;
        timerBar.setFraction(1.0);
        timer.restart();
        answerField.requestFocusInWindow();
    }

    private void updateScore() {
        correctLabel.setText(String.valueOf(model.getCorrect()));
        incorrectLabel.setText(String.valueOf(model.getIncorrect()));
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

    private void newQuestion() {
        model.nextWord();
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
        if (model.check(guess)) {
            showFeedback("Correct! " + word, GOOD);
        } else {
            showFeedback("Not quite. The word was " + word, BAD);
        }
        finishWord();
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
        model.recordTimeout();
        showFeedback("Time's up! The word was " + model.getAnswer(), BAD);
        finishWord();
    }

    private void finishWord() {
        updateScore();
        wordsThisRound++;
        if (wordsThisRound % WORDS_PER_ROUND == 0) {
            showRoundSummary();
        }
        model.nextWord();
        showWord();
    }

    private void showRoundSummary() {
        timer.stop();                                // pause while the dialog is open
        String message = "Round complete!\nCorrect: " + model.getCorrect()
                       + "\nIncorrect: " + model.getIncorrect();
        JOptionPane.showMessageDialog(this, message, "Round summary",
                                      JOptionPane.INFORMATION_MESSAGE);
    }
}
