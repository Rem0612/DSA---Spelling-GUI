// ===== GameModel.java =====
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Model: chooses words, scrambles them, checks answers, scores them. No GUI code.
 *
 * LESSONS APPLIED IN THIS CLASS (each one does a real job in the game)
 *   Module 1, Lesson 2 - QUEUE (CircularDeque): the words of a round wait in a queue.
 *                         dequeue = next word, enqueue = SKIP sends a word to the back,
 *                         pushFront = UNDO returns the unanswered word to the front (deque).
 *   Module 1, Lesson 2 - STACK (LinkedStack): every answer is pushed so UNDO pops the last one (LIFO).
 *   Module 1, Lesson 2 - DOUBLY LINKED LIST: the full answer history, browsed in the History tab.
 *   Module 2, Lesson 2 - MAP (HashMap): word -> WordStat (attempts and correct answers).
 *   Module 2, Lesson 2 - SET (TreeSet) + SetOperations: sets of correct and missed words.
 *                         The DIFFERENCE (missed - correct) is the PRACTICE round's word list.
 *                         (Java's TreeSet is itself backed by a Red-Black tree - Module 2, Lesson 1.)
 *
 * SCORING: a correct word earns 10 x level points, plus 1 point per 3 seconds left on the clock,
 * minus 2 points per hint used (never less than 1). Wrong answers and time-outs earn 0.
 */
public class GameModel {

    public static final int ROUND_SIZE = 10;

    private final Random random = new Random();
    private String category = WordBank.CATEGORIES[0];
    private int level = 1;                           // 1 to 3
    private WordEntry current;
    private String scrambled = "";
    private int hintsShown = 0;
    private int roundNumber = 0;
    private int roundSize = 0;
    private boolean practice = false;                // true during a practice round

    // ---- Module 1 structures
    private final CircularDeque<WordEntry> roundQueue = new CircularDeque<>(ROUND_SIZE + 2);
    private final LinkedStack<AnswerRecord> undoStack = new LinkedStack<>();
    private final DoublyLinkedList<AnswerRecord> history = new DoublyLinkedList<>();

    // ---- Module 2 structures
    private final Map<String, WordStat> stats = new HashMap<>();
    private final Set<String> allCorrect = new TreeSet<>();
    private final Set<String> allMissed = new TreeSet<>();
    private final Map<Integer, Set<String>> roundCorrect = new TreeMap<>();
    private final Map<Integer, Set<String>> roundMissed = new TreeMap<>();
    private final Map<Integer, Integer> roundPoints = new TreeMap<>();

    private int correct, incorrect, totalPoints;

    public GameModel() {
        startRound();
        advance();
    }

    public void setCategory(String category) {
        this.category = category;
        newRound();
    }

    public void setLevel(int level) {
        this.level = level;
        newRound();
    }

    // =====================================================================  rounds and the queue

    private void newRound() {
        startRound();
        advance();
    }

    /** Fills the queue with a shuffled selection of words (no word appears twice in a round). */
    private void startRound() {
        List<WordEntry> pool = WordBank.find(category, level);     // Map lookup in WordBank
        fillQueue(pool);
        practice = false;
    }

    private void fillQueue(List<WordEntry> pool) {
        Collections.shuffle(pool, random);
        roundQueue.clear();
        roundSize = Math.min(ROUND_SIZE, pool.size());
        for (int i = 0; i < roundSize; i++) {
            roundQueue.enqueue(pool.get(i));                       // enqueue at the rear
        }
        roundNumber++;
    }

    /** The next word is the one at the FRONT of the queue (dequeue, FIFO). */
    private void advance() {
        current = roundQueue.dequeue();
        hintsShown = 0;
        scrambled = scramble(current.word());
    }

    /** Call after answering: true when that was the last word of the round. */
    public boolean isRoundOver() {
        return roundQueue.isEmpty();
    }

    /** Moves on to the next word (or starts a normal round when the last one was answered). */
    public void nextWord() {
        if (roundQueue.isEmpty()) {
            startRound();
        }
        advance();
    }

    /** SKIP: the current word goes to the BACK of the queue. Not possible on the last word. */
    public boolean skip() {
        if (roundQueue.isEmpty()) {
            return false;
        }
        roundQueue.enqueue(current);
        advance();
        return true;
    }

    // =====================================================================  practice (Set difference)

    /** Words you missed and have not answered correctly yet: the SET DIFFERENCE missed - correct. */
    public Set<String> practiceWords() {
        return SetOperations.difference(allMissed, allCorrect);
    }

    /** Starts a round made only of the words you still have to practice. False when there are none. */
    public boolean startPractice() {
        Set<String> todo = practiceWords();
        List<WordEntry> pool = new ArrayList<>();
        for (WordEntry entry : WordBank.all()) {
            if (todo.contains(entry.word())) {
                pool.add(entry);
            }
        }
        if (pool.isEmpty()) {
            return false;
        }
        fillQueue(pool);
        practice = true;
        advance();
        return true;
    }

    public boolean isPracticeRound() { return practice; }
    public int getRoundNumber()      { return roundNumber; }
    public int getRoundSize()        { return roundSize; }
    public String getCategory()      { return category; }
    public int getLevel()            { return level; }

    /** Position in the round: words still waiting in the queue are subtracted from the total. */
    public int getWordNumber()  { return roundSize - roundQueue.size(); }

    /** Peek at the front of the queue without removing it (without giving the word away). */
    public String peekNextInfo() {
        WordEntry next = roundQueue.peekFront();
        return (next == null) ? "none (last word)" : next.word().length() + " letters";
    }

    // =====================================================================  scrambling and hints

    /** Scrambles the current word again (the player clicked the tiles). */
    public void reshuffle() {
        scrambled = scramble(current.word());
    }

    private String scramble(String word) {
        char[] letters = word.toCharArray();
        for (int attempt = 0; attempt < 10; attempt++) {
            for (int i = letters.length - 1; i > 0; i--) {         // Fisher-Yates shuffle on an array
                int j = random.nextInt(i + 1);
                char temp = letters[i];
                letters[i] = letters[j];
                letters[j] = temp;
            }
            if (!new String(letters).equals(word)) {
                break;
            }
        }
        return new String(letters).toUpperCase();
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

    // =====================================================================  answers, undo, statistics

    /** Compares the guess with the word (ignoring case), scores it and records the answer. */
    public AnswerRecord submit(String guess, int secondsLeft) {
        boolean right = guess.trim().equalsIgnoreCase(current.word());
        int points = right ? Math.max(1, 10 * current.level() + secondsLeft / 3 - 2 * hintsShown) : 0;
        return record(new AnswerRecord(current, guess.trim(), right, false, roundNumber, points));
    }

    public AnswerRecord timeout() {
        return record(new AnswerRecord(current, "", false, true, roundNumber, 0));
    }

    private AnswerRecord record(AnswerRecord r) {
        undoStack.push(r);                  // STACK: newest answer on top
        history.addLast(r);                 // DOUBLY LINKED LIST: keep the full history
        tally(r);
        return r;
    }

    /** Updates the score, the statistics Map and the Sets for one answer. */
    private void tally(AnswerRecord r) {
        String word = r.entry().word();
        WordStat stat = stats.get(word);                    // Map lookup
        if (stat == null) {
            stat = new WordStat();
            stats.put(word, stat);                          // Map insert
        }
        stat.attempts++;
        if (r.correct()) {
            stat.correct++;
            correct++;
            totalPoints += r.points();
            roundPoints.merge(r.round(), r.points(), Integer::sum);
            allCorrect.add(word);                           // Set add (duplicates are ignored)
            roundCorrect.computeIfAbsent(r.round(), k -> new TreeSet<>()).add(word);
        } else {
            incorrect++;
            allMissed.add(word);
            roundMissed.computeIfAbsent(r.round(), k -> new TreeSet<>()).add(word);
        }
    }

    /** UNDO is only allowed for answers given in the current round. */
    public boolean canUndo() {
        return !undoStack.isEmpty() && undoStack.peek().round() == roundNumber;
    }

    /** Reverses the most recent answer (LIFO). Returns it, or null when there is nothing to undo. */
    public AnswerRecord undo() {
        if (!canUndo()) {
            return null;
        }
        AnswerRecord last = undoStack.pop();                // STACK pop: the newest answer
        history.removeLast();                               // keep the list in step with the stack
        roundQueue.pushFront(current);                      // DEQUE: unanswered word returns to the FRONT
        current = last.entry();
        hintsShown = 0;
        scrambled = scramble(current.word());
        rebuildFromHistory();
        return last;
    }

    /** Recomputes score, Map and Sets by traversing the history list (O(n)). */
    private void rebuildFromHistory() {
        correct = 0;
        incorrect = 0;
        totalPoints = 0;
        stats.clear();
        allCorrect.clear();
        allMissed.clear();
        roundCorrect.clear();
        roundMissed.clear();
        roundPoints.clear();
        for (AnswerRecord r : history) {                    // traversal, head to tail
            tally(r);
        }
    }

    // =====================================================================  round results

    public int getRoundPoints() {
        return roundPoints.getOrDefault(roundNumber, 0);
    }

    public int getRoundCorrectCount() {
        return roundCorrect.getOrDefault(roundNumber, Set.of()).size();
    }

    /** Text for the dialog shown when a round is finished. */
    public String roundSummary() {
        Set<String> bad = roundMissed.getOrDefault(roundNumber, Set.of());
        StringBuilder text = new StringBuilder(practice ? "Practice round complete!\n" : "Round " + roundNumber + " complete!\n");
        text.append("Points: ").append(getRoundPoints()).append("   Correct: ").append(getRoundCorrectCount())
            .append(" of ").append(roundSize);
        if (!bad.isEmpty()) {
            text.append("\nStudy these: ").append(String.join(", ", bad));
        }
        return text.toString();
    }

    // =====================================================================  read access

    public Set<String> getCorrectWords() { return Collections.unmodifiableSet(allCorrect); }
    public Set<String> getMissedWords()  { return Collections.unmodifiableSet(allMissed); }

    /** Round numbers in which at least one answer was given, oldest first. */
    public List<Integer> getPlayedRounds() {
        Set<Integer> rounds = new TreeSet<>(roundCorrect.keySet());
        rounds.addAll(roundMissed.keySet());
        return new ArrayList<>(rounds);
    }

    public Set<String> getRoundCorrectWords(int round) {
        return Collections.unmodifiableSet(roundCorrect.getOrDefault(round, Set.of()));
    }

    public Map<String, WordStat> getStats()                 { return Collections.unmodifiableMap(stats); }
    public DoublyLinkedList<AnswerRecord> getHistory()      { return history; }
    public int getUndoDepth()                               { return undoStack.size(); }

    public String getScrambled() { return scrambled; }
    public String getClue()      { return current.clue(); }
    public String getAnswer()    { return current.word(); }
    public int getCorrect()      { return correct; }
    public int getIncorrect()    { return incorrect; }
    public int getTotalPoints()  { return totalPoints; }
}
