// ===== WordData.java =====
// =====================================================================================
// WordData.java - the data the game works with.
//   WordEntry    one word + clue + category
//   WordBank     all words (ArrayList + HashMap index)      Module 1 L2, Module 2 L2
//   WordStat     per-word statistics stored in a Map         Module 2 L2
//   AnswerRecord one answered word + its points (stack / linked list)  Module 1 L2
// =====================================================================================

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One vocabulary word with its clue and category. */
record WordEntry(String word, String clue, String category) {

    /** Level is decided by word length: 1 = 3-5, 2 = 6-8, 3 = 9 or more letters. */
    public int level() {
        int n = word.length();
        if (n <= 5) {
            return 1;
        }
        return (n <= 8) ? 2 : 3;
    }
}

/**
 * Holds every word the game can use. Add your own rows to the table below, or add words
 * while the game runs from the Library tab.
 *
 * LESSONS APPLIED
 *   - Module 1, Lesson 2: ARRAY (the DATA table) and ArrayList (a resizable array) for ENTRIES.
 *   - Module 2, Lesson 2: MAP - INDEX is a HashMap from "category|level" to the list of words,
 *     so find() is one hash lookup, O(1).
 *   - Module 3, Lesson 4: findByScan() is the original LINEAR scan, O(n); it is kept so the
 *     two approaches can be compared (O(n) versus O(1)).
 */
class WordBank {

    public static final String[] CATEGORIES = {"Animals", "Countries", "Java Terms"};
    public static final String[] LEVEL_NAMES =
        {"Level 1 (3-5 letters)", "Level 2 (6-8 letters)", "Level 3 (9+ letters)"};

    // category, word, clue
    private static final String[][] DATA = {
        // ---- Animals ----
        {"Animals", "lion", "King of the jungle"},
        {"Animals", "bear", "Large furry animal that hibernates"},
        {"Animals", "zebra", "Striped horse-like animal"},
        {"Animals", "wolf", "Wild relative of the dog that howls"},
        {"Animals", "tiger", "Big cat with orange and black stripes"},
        {"Animals", "horse", "You can ride it"},
        {"Animals", "giraffe", "Tallest land animal"},
        {"Animals", "penguin", "Flightless bird of the Antarctic"},
        {"Animals", "dolphin", "Clever sea mammal that clicks and whistles"},
        {"Animals", "leopard", "Spotted big cat"},
        {"Animals", "buffalo", "Large horned animal of the plains"},
        {"Animals", "hedgehog", "Small spiny animal"},
        {"Animals", "kangaroo", "Hops and carries its young in a pouch"},
        {"Animals", "squirrel", "Bushy-tailed animal that stores nuts"},
        {"Animals", "crocodile", "Large reptile with powerful jaws"},
        {"Animals", "porcupine", "Rodent covered in sharp quills"},
        {"Animals", "chameleon", "Lizard that changes color"},
        {"Animals", "armadillo", "Armored mammal that curls into a ball"},
        {"Animals", "orangutan", "Red-haired ape from Borneo"},
        {"Animals", "salamander", "Amphibian that looks like a lizard"},
        // ---- Countries ----
        {"Countries", "Peru", "Home of Machu Picchu"},
        {"Countries", "Cuba", "Caribbean island nation, capital Havana"},
        {"Countries", "Italy", "Boot-shaped country in Europe"},
        {"Countries", "India", "Country of the Taj Mahal"},
        {"Countries", "Japan", "Island nation, capital Tokyo"},
        {"Countries", "Egypt", "Land of the pyramids"},
        {"Countries", "Chile", "Long, narrow country along the Andes"},
        {"Countries", "Germany", "Its capital is Berlin"},
        {"Countries", "Finland", "Land of a thousand lakes"},
        {"Countries", "Morocco", "North African country, capital Rabat"},
        {"Countries", "Vietnam", "Southeast Asian country, capital Hanoi"},
        {"Countries", "Denmark", "Nordic country, capital Copenhagen"},
        {"Countries", "Thailand", "Southeast Asian country, capital Bangkok"},
        {"Countries", "Portugal", "Lisbon is its capital"},
        {"Countries", "Malaysia", "Kuala Lumpur is its capital"},
        {"Countries", "Argentina", "South American country famous for tango"},
        {"Countries", "Indonesia", "Island country with over 17,000 islands"},
        {"Countries", "Venezuela", "South American country, capital Caracas"},
        {"Countries", "Singapore", "City-state in Southeast Asia"},
        {"Countries", "Australia", "Country and continent"},
        {"Countries", "Switzerland", "Alpine country famous for chocolate"},
        {"Countries", "Madagascar", "Large island off Africa's east coast"},
        // ---- Java Terms ----
        {"Java Terms", "class", "Blueprint for objects"},
        {"Java Terms", "int", "Primitive type for whole numbers"},
        {"Java Terms", "loop", "Repeats a block of code"},
        {"Java Terms", "void", "Return type meaning nothing is returned"},
        {"Java Terms", "array", "Fixed-size list of values"},
        {"Java Terms", "swing", "Java toolkit for building GUIs"},
        {"Java Terms", "byte", "Eight bits"},
        {"Java Terms", "this", "Reference to the current object"},
        {"Java Terms", "string", "Sequence of characters"},
        {"Java Terms", "object", "An instance of a class"},
        {"Java Terms", "method", "Named block of code inside a class"},
        {"Java Terms", "static", "Belongs to the class, not to an object"},
        {"Java Terms", "boolean", "Type that is either true or false"},
        {"Java Terms", "package", "Groups related classes together"},
        {"Java Terms", "variable", "Named storage for a value"},
        {"Java Terms", "compiler", "Turns source code into bytecode"},
        {"Java Terms", "listener", "Object that reacts to events"},
        {"Java Terms", "interface", "Contract of methods a class can implement"},
        {"Java Terms", "inheritance", "A class gets features from a parent class"},
        {"Java Terms", "polymorphism", "One interface, many forms"},
        {"Java Terms", "constructor", "Special method that creates an object"},
        {"Java Terms", "exception", "Event that disrupts normal program flow"},
        {"Java Terms", "encapsulation", "Hiding data behind methods"},
        {"Java Terms", "overriding", "Replacing an inherited method"},
        {"Java Terms", "arraylist", "Resizable list class (one word)"},
    };

    /** Module 1: ArrayList - all words in insertion order. */
    private static final List<WordEntry> ENTRIES = new ArrayList<>();

    /** Module 2: Map (HashMap) - "category|level" -> words, for O(1) lookups. */
    private static final Map<String, List<WordEntry>> INDEX = new HashMap<>();

    static {
        for (String[] row : DATA) {
            ENTRIES.add(new WordEntry(row[1], row[2], row[0]));
        }
        rebuildIndex();
    }

    private static String key(String category, int level) {
        return category + "|" + level;
    }

    private static void rebuildIndex() {
        INDEX.clear();
        for (WordEntry entry : ENTRIES) {
            // Map insert: computeIfAbsent creates the list the first time a key is seen
            INDEX.computeIfAbsent(key(entry.category(), entry.level()), k -> new ArrayList<>()).add(entry);
        }
    }

    /** Returns every word in the category at the given level (1 to 3) using the Map index. */
    public static List<WordEntry> find(String category, int level) {
        return new ArrayList<>(INDEX.getOrDefault(key(category, level), new ArrayList<>()));
    }

    /** The original approach: LINEAR scan of every word (O(n)). */
    public static List<WordEntry> findByScan(String category, int level) {
        List<WordEntry> result = new ArrayList<>();
        for (WordEntry entry : ENTRIES) {
            if (entry.category().equals(category) && entry.level() == level) {
                result.add(entry);
            }
        }
        return result;
    }

    /** A copy of the whole word list in insertion order. */
    public static List<WordEntry> all() {
        return new ArrayList<>(ENTRIES);
    }

    /** Adds a word; returns false when the same word already exists. */
    public static boolean add(WordEntry entry) {
        for (WordEntry e : ENTRIES) {
            if (e.word().equalsIgnoreCase(entry.word())) {
                return false;
            }
        }
        ENTRIES.add(entry);
        rebuildIndex();
        return true;
    }

    /** Removes a word. Returns null on success, or the reason it could not be removed. */
    public static String remove(String word) {
        WordEntry target = null;
        for (WordEntry e : ENTRIES) {
            if (e.word().equalsIgnoreCase(word)) {
                target = e;
            }
        }
        if (target == null) {
            return "That word is not in the library.";
        }
        if (find(target.category(), target.level()).size() <= 1) {
            return "Every category/level needs at least one word, so this one must stay.";
        }
        ENTRIES.remove(target);
        rebuildIndex();
        return null;
    }
}

/** The VALUE stored in the statistics Map (Module 2, Lesson 2): word -> WordStat. */
class WordStat {
    public int attempts;
    public int correct;

    public double accuracy() {
        return (attempts == 0) ? 0.0 : (double) correct / attempts;
    }
}

/**
 * One answered word. These records are pushed on the undo STACK and appended to the history
 * DOUBLY LINKED LIST (Module 1, Lesson 2).
 */
record AnswerRecord(WordEntry entry, String guess, boolean correct, boolean timedOut, int round, int points) {
}
