package com.spellinggui;

/** One vocabulary word with its clue and category. */
public record WordEntry(String word, String clue, String category) {

    /** Level is decided by word length: 1 = 3-5, 2 = 6-8, 3 = 9 or more letters. */
    public int level() {
        int n = word.length();
        if (n <= 5) {
            return 1;
        }
        return (n <= 8) ? 2 : 3;
    }
}
