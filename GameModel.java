package com.spellinggui;

import java.util.List;
import java.util.Random;

/** Model: chooses words, scrambles them, checks answers, keeps score. No GUI code. */
public class GameModel {

    private final Random random = new Random();
    private String category = WordBank.CATEGORIES[0];
    private int level = 1;                 // 1 to 3
    private WordEntry current;
    private String scrambled = "";
    private int hintsShown = 0;
    private int correct, incorrect;

    public GameModel() {
        nextWord();
    }

    public void setCategory(String category) { this.category = category; }
    public void setLevel(int level)          { this.level = level; }

    /** Picks a new word (never the same one twice in a row) and scrambles it. */
    public void nextWord() {
        List<WordEntry> pool = WordBank.find(category, level);
        WordEntry next;
        do {
            next = pool.get(random.nextInt(pool.size()));
        } while (pool.size() > 1 && next == current);
        current = next;
        hintsShown = 0;
        scrambled = scramble(next.word());
    }

    /** Scrambles the current word again (the player clicked the tiles). */
    public void reshuffle() {
        scrambled = scramble(current.word());
    }

    private String scramble(String word) {
        char[] letters = word.toCharArray();
        for (int attempt = 0; attempt < 10; attempt++) {
            for (int i = letters.length - 1; i > 0; i--) {   // Fisher-Yates shuffle
                int j = random.nextInt(i + 1);
                char temp = letters[i];
                letters[i] = letters[j];
                letters[j] = temp;
            }
            if (!new String(letters).equals(word)) {
                break;                                        // different from the original
            }
        }
        return new String(letters).toUpperCase();
    }

    /** Compares the guess with the word (ignoring case) and updates the score. */
    public boolean check(String guess) {
        boolean isRight = guess.trim().equalsIgnoreCase(current.word());
        if (isRight) {
            correct++;
        } else {
            incorrect++;
        }
        return isRight;
    }

    public void recordTimeout() {
        incorrect++;
    }

    /** Shows one more letter, but never the whole word. */
    public void revealHint() {
        if (hintsShown < current.word().length() - 1) {
            hintsShown++;
        }
    }

    /** For example "G I _ _ _ _ _" when two letters are revealed. */
    public String getHintDisplay() {
        String word = current.word().toUpperCase();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            text.append(i < hintsShown ? word.charAt(i) : '_');
            if (i < word.length() - 1) {
                text.append(' ');
            }
        }
        return text.toString();
    }

    public String getScrambled() { return scrambled; }
    public String getClue()      { return current.clue(); }
    public String getAnswer()    { return current.word(); }
    public int getCorrect()      { return correct; }
    public int getIncorrect()    { return incorrect; }
}
