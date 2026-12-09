package com.spellinggui;

import java.util.Arrays;

/** Simple test plan for the model and word bank (no GUI needed). */
public class GameModelTest {

    private static int failures = 0;

    private static void check(boolean condition, String message) {
        if (!condition) {
            failures++;
            System.out.println("FAIL: " + message);
        }
    }

    private static String sorted(String s) {
        char[] chars = s.toLowerCase().toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }

    public static void main(String[] args) {
        // every category and level has words
        for (String category : WordBank.CATEGORIES) {
            for (int level = 1; level <= 3; level++) {
                check(!WordBank.find(category, level).isEmpty(),
                      "no words for " + category + " level " + level);
            }
        }

        GameModel m = new GameModel();
        for (String category : WordBank.CATEGORIES) {
            for (int level = 1; level <= 3; level++) {
                m.setCategory(category);
                m.setLevel(level);
                String previous = "";
                for (int n = 0; n < 500; n++) {
                    m.nextWord();
                    String word = m.getAnswer();
                    String id = category + " L" + level + " " + word;
                    check(sorted(word).equals(sorted(m.getScrambled())), "not a permutation: " + id);
                    check(!word.equalsIgnoreCase(m.getScrambled()), "scramble equals word: " + id);
                    check(!word.equals(previous), "repeated word: " + id);
                    previous = word;
                }
            }
        }

        // checking answers and scoring
        GameModel s = new GameModel();
        check(s.getCorrect() == 0 && s.getIncorrect() == 0, "score should start at 0");
        check(s.check(s.getAnswer()), "exact answer accepted");
        check(s.check("  " + s.getAnswer().toUpperCase() + " "), "case and spaces ignored");
        check(!s.check("zzz"), "wrong answer rejected");
        s.recordTimeout();
        check(s.getCorrect() == 2 && s.getIncorrect() == 2, "score counts wrong");

        // hints
        GameModel h = new GameModel();
        int length = h.getAnswer().length();
        String blank = h.getHintDisplay();
        check(blank.replace(" ", "").equals("_".repeat(length)), "hint starts blank");
        h.revealHint();
        check(h.getHintDisplay().charAt(0) != '_', "first hint reveals a letter");
        for (int i = 0; i < 30; i++) {
            h.revealHint();
        }
        check(h.getHintDisplay().endsWith("_"), "hint never reveals the whole word");

        System.out.println(failures == 0 ? "All tests passed." : failures + " failure(s).");
    }
}
