// ===== TabPanels.java =====
// =====================================================================================
// TabPanels.java - the LEADERBOARD, STATS, HISTORY and LIBRARY tabs.
//
//   LeaderboardPanel : Map (best score per player), MERGE sort (ranking),
//                      LINEAR search ("your rank")                      Modules 2 and 3
//   StatsPanel       : Map (word statistics), INSERTION sort, Set operations
//                      -> study lists and the PRACTICE round            Modules 2 and 3
//   HistoryPanel     : doubly linked list traversal, undo stack          Module 1
//   LibraryModel/Panel: AVL tree (alphabetical word list), hash table (exact lookup),
//                      BINARY search (prefix search). Only an ADMIN account may add or
//                      delete words.                                    Modules 1, 2 and 3
// =====================================================================================
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// =====================================================================================  LEADERBOARD

/**
 * LEADERBOARD tab: every player's best finished round, one board per category and level
 * ("Animals - Level 1", "Animals - Level 2", ... "Java Terms - Level 3").
 *
 * LESSONS APPLIED
 *   Map (Module 2 L2)             a LinkedHashMap groups the saved rounds by player and keeps each
 *                                 player's best score and number of rounds.
 *   Merge sort (Module 3 L2)      ranks the players by score. It is STABLE: players with equal
 *                                 scores stay in the order in which they first appeared.
 *   Linear search (Module 3 L1)   finds the logged-in player's position in the ranking (the list is
 *                                 sorted by score, not by name, so a scan is the right tool).
 */
class LeaderboardPanel extends JPanel {

    /** One player's line on a board. */
    private static class Row {
        final String player;
        int best;
        int bestCorrect;
        int bestTotal;
        long bestTime;
        int rounds;
        Row(String player) {
            this.player = player;
        }
    }

    private final Database database;
    private final Account account;
    private final DefaultListModel<String> boardNames = new DefaultListModel<>();
    private final JList<String> boardList = new JList<>(boardNames);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Rank", "Player", "Best score", "Correct", "Rounds", "Date"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel titleLabel = new JLabel(" ");
    private final JLabel rankLabel = new JLabel(" ");

    LeaderboardPanel(Database database, Account account) {
        this.database = database;
        this.account = account;
        setLayout(new BorderLayout(12, 8));
        setBorder(new EmptyBorder(12, 14, 12, 14));

        for (String category : WordBank.CATEGORIES) {
            for (int level = 1; level <= 3; level++) {
                boardNames.addElement(category + " - Level " + level);
            }
        }
        boardList.setSelectedIndex(0);
        boardList.setFont(new Font("SansSerif", Font.PLAIN, 14));
        boardList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refresh();
            }
        });
        JScrollPane listScroll = new JScrollPane(boardList);
        listScroll.setBorder(BorderFactory.createTitledBorder("Boards"));
        listScroll.setPreferredSize(new Dimension(200, 300));
        add(listScroll, BorderLayout.WEST);

        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                boolean mine = account.username().equalsIgnoreCase(String.valueOf(t.getValueAt(row, 1)));
                c.setFont(c.getFont().deriveFont(mine ? Font.BOLD : Font.PLAIN));
                if (!selected) {
                    c.setBackground(mine ? new Color(0xFFE9B8) : Color.WHITE);   // highlight my own row
                }
                return c;
            }
        });
        JPanel center = new JPanel(new BorderLayout(0, 6));
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        center.add(titleLabel, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        rankLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        center.add(rankLabel, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);
        refresh();
    }

    void refresh() {
        int index = Math.max(0, boardList.getSelectedIndex());
        String category = WordBank.CATEGORIES[index / 3];
        int level = index % 3 + 1;
        titleLabel.setText(category + " - Level " + level);

        // Map: group the saved rounds by player, in the order they happened
        Map<String, Row> byPlayer = new LinkedHashMap<>();
        for (ScoreEntry e : database.scoresFor(category, level)) {
            Row row = byPlayer.computeIfAbsent(e.username().toLowerCase(), k -> new Row(e.username()));
            row.rounds++;
            if (e.score() > row.best || row.rounds == 1) {
                row.best = e.score();
                row.bestCorrect = e.correct();
                row.bestTotal = e.total();
                row.bestTime = e.timeMillis();
            }
        }

        // merge sort: highest score first; equal scores keep their original order (stable)
        Row[] ranking = byPlayer.values().toArray(new Row[0]);
        Sorter.mergeSort(ranking, (a, b) -> Integer.compare(b.best, a.best));

        tableModel.setRowCount(0);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        for (int i = 0; i < ranking.length; i++) {
            Row r = ranking[i];
            tableModel.addRow(new Object[]{i + 1, r.player, r.best, r.bestCorrect + " / " + r.bestTotal,
                                           r.rounds, format.format(new Date(r.bestTime))});
        }

        // linear search: where is the logged-in player in the ranking?
        String[] names = new String[ranking.length];
        for (int i = 0; i < ranking.length; i++) {
            names[i] = ranking[i].player.toLowerCase();
        }
        Searcher.Result mine = Searcher.linear(names, account.username().toLowerCase());
        if (ranking.length == 0) {
            rankLabel.setText("No scores yet. Finish a round on the Play tab to be the first!");
        } else if (mine.found()) {
            rankLabel.setText("Your rank: #" + (mine.index + 1) + " of " + ranking.length
                              + "  (best score " + ranking[mine.index].best + ")");
        } else {
            rankLabel.setText("You have no score on this board yet. " + ranking.length + " player(s) are ranked.");
        }
    }
}

// =====================================================================================  LIBRARY

/**
 * Model of the Library tab.
 *   tree      : an AVL tree (Module 2 L1) - its in-order traversal is the alphabetical word list.
 *   hashIndex : a chained hash table (Module 3 L3) - exact word lookup in O(1).
 *   Prefix search uses BINARY search (Module 3 L1) on the sorted keys.
 * Only an ADMIN account may change the library; the check is made here as well as in the screen.
 */
class LibraryModel {

    /** Result of a search: the exact word (or null) and every word that starts with the text. */
    static class SearchResult {
        WordEntry exact;
        final List<String> prefixMatches = new ArrayList<>();
    }

    private final Database database;
    private final AvlTree<String, WordEntry> tree = new AvlTree<>();
    private final ChainedHashTable<String, WordEntry> hashIndex = new ChainedHashTable<>(101);

    LibraryModel(Database database) {
        this.database = database;
        for (WordEntry entry : WordBank.all()) {
            String key = entry.word().toLowerCase();
            tree.insert(key, entry);
            hashIndex.put(key, entry);
        }
    }

    List<String> sortedWords() { return tree.inOrderKeys(); }          // in-order traversal = A to Z
    WordEntry get(String key)  { return tree.find(key); }
    int size()                 { return tree.size(); }
    int treeHeight()           { return tree.height(); }

    /** Returns null when the word was added, otherwise the reason it was refused. */
    String add(Account who, String word, String clue, String category) {
        if (who.role() != Role.ADMIN) {
            return "Only an administrator account can add words.";
        }
        word = word.trim();
        clue = clue.trim();
        if (!word.matches("[A-Za-z]{3,14}")) {
            return "The word must be 3 to 14 letters (A-Z only).";
        }
        if (clue.isEmpty()) {
            return "Please type a clue.";
        }
        String key = word.toLowerCase();
        if (hashIndex.containsKey(key)) {
            return "That word is already in the library.";
        }
        WordEntry entry = new WordEntry(word, clue, category);
        if (!WordBank.add(entry)) {
            return "That word is already in the library.";
        }
        tree.insert(key, entry);                  // AVL insertion (rotates to stay balanced)
        hashIndex.put(key, entry);
        try {
            database.recordWordAdded(entry);      // remember it for the next start
        } catch (RuntimeException e) {
            return "Added, but it could not be saved: " + e.getMessage();
        }
        return null;
    }

    /** Returns null when the word was deleted, otherwise the reason it was kept. */
    String delete(Account who, String key) {
        if (who.role() != Role.ADMIN) {
            return "Only an administrator account can delete words.";
        }
        String error = WordBank.remove(key);
        if (error != null) {
            return error;
        }
        tree.delete(key);                         // AVL deletion (rotates to stay balanced)
        hashIndex.remove(key);
        try {
            database.recordWordRemoved(key);
        } catch (RuntimeException e) {
            return "Deleted, but it could not be saved: " + e.getMessage();
        }
        return null;
    }

    SearchResult search(String text) {
        String key = text.trim().toLowerCase();
        SearchResult result = new SearchResult();
        result.exact = hashIndex.get(key);                           // hash lookup, O(1)
        String[] sorted = tree.inOrderKeys().toArray(new String[0]);
        Searcher.Result position = Searcher.binary(sorted, key);     // binary search, O(log n)
        for (int i = position.insertionPoint; i < sorted.length && sorted[i].startsWith(key); i++) {
            result.prefixMatches.add(sorted[i]);                     // sorted order: matches are side by side
        }
        return result;
    }
}

/** LIBRARY tab: browse the words (alphabetical), find them, and (administrators only) add or delete. */
class LibraryPanel extends JPanel {

    private final LibraryModel library;
    private final Account account;
    private final boolean admin;
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> wordList = new JList<>(listModel);
    private final JLabel infoLabel = new JLabel(" ");
    private final JTextArea detailArea = Ui.readOnlyArea(3, 30);
    private final JTextField findField = new JTextField(14);
    private final JTextField wordField = new JTextField(10);
    private final JTextField clueField = new JTextField(16);
    private final JComboBox<String> categoryBox = new JComboBox<>(WordBank.CATEGORIES);
    private final JButton addButton = Ui.button("Add word", e -> doAdd());
    private final JButton deleteButton = Ui.button("Delete selected word", e -> deleteSelected());
    private final JLabel messageLabel = new JLabel(" ");

    LibraryPanel(LibraryModel library, Account account) {
        this.library = library;
        this.account = account;
        this.admin = account.role() == Role.ADMIN;
        setLayout(new BorderLayout(12, 8));
        setBorder(new EmptyBorder(12, 14, 12, 14));

        infoLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        add(infoLabel, BorderLayout.NORTH);

        JScrollPane listScroll = new JScrollPane(wordList);
        listScroll.setPreferredSize(new Dimension(190, 300));
        wordList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });
        add(listScroll, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(section("Selected word", detailArea, deleteButton));
        right.add(Box.createVerticalStrut(8));
        right.add(buildFindSection());
        right.add(Box.createVerticalStrut(8));
        right.add(buildAddSection());
        add(right, BorderLayout.CENTER);

        messageLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        add(messageLabel, BorderLayout.SOUTH);
        refresh();
    }

    private JPanel section(String title, JComponent main, JComponent extra) {
        JPanel p = new JPanel(new BorderLayout(6, 4));
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(main, BorderLayout.CENTER);
        if (extra != null) {
            p.add(extra, BorderLayout.SOUTH);
        }
        return p;
    }

    private JPanel buildFindSection() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row.add(new JLabel("Word or start of a word:"));
        row.add(findField);
        row.add(Ui.button("Find", e -> doFind()));
        findField.addActionListener(e -> doFind());
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder("Find a word"));
        p.add(row, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildAddSection() {
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 4));
        form.add(new JLabel("Word:"));
        form.add(wordField);
        form.add(new JLabel("Clue:"));
        form.add(clueField);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);
        JPanel p = section(admin ? "Add a word to the game (administrator)" : "Add a word (administrators only)",
                           form, addButton);
        // only an administrator account may change the library
        for (JComponent c : new JComponent[]{wordField, clueField, categoryBox, addButton, deleteButton}) {
            c.setEnabled(admin);
        }
        return p;
    }

    /** Reloads the list from the AVL tree (in-order traversal gives alphabetical order). */
    void refresh() {
        String selected = wordList.getSelectedValue();
        listModel.clear();
        for (String word : library.sortedWords()) {
            listModel.addElement(word);
        }
        if (selected != null) {
            wordList.setSelectedValue(selected, true);
        }
        infoLabel.setText("Words: " + library.size() + "   |   AVL tree height: " + library.treeHeight()
                          + "   |   " + (admin ? "You are an administrator: you can add and delete words."
                                               : "Only an administrator account can add or delete words."));
        infoLabel.setForeground(admin ? new Color(0x1E7B34) : new Color(0x8A5A00));
    }

    private void showDetails() {
        String key = wordList.getSelectedValue();
        if (key == null) {
            detailArea.setText("");
            return;
        }
        WordEntry e = library.get(key);
        detailArea.setText(e.word() + "  (" + e.word().length() + " letters, level " + e.level() + ")\n"
                         + "Category: " + e.category() + "\nClue: " + e.clue());
    }

    private void doFind() {
        String text = findField.getText().trim();
        if (text.isEmpty()) {
            setMessage("Type a word, or the first letters of one.", false);
            return;
        }
        LibraryModel.SearchResult r = library.search(text);
        if (r.exact != null) {
            wordList.setSelectedValue(r.exact.word().toLowerCase(), true);
            setMessage("Found \"" + r.exact.word() + "\"" + (r.prefixMatches.size() > 1
                       ? " (" + (r.prefixMatches.size() - 1) + " more word(s) start with the same letters)" : ""), true);
        } else if (!r.prefixMatches.isEmpty()) {
            wordList.setSelectedValue(r.prefixMatches.get(0), true);
            setMessage(r.prefixMatches.size() + " word(s) start with \"" + text + "\": "
                       + String.join(", ", r.prefixMatches.subList(0, Math.min(6, r.prefixMatches.size()))), true);
        } else {
            setMessage("No word starts with \"" + text + "\".", false);
        }
    }

    private void doAdd() {
        String error = library.add(account, wordField.getText(), clueField.getText(), (String) categoryBox.getSelectedItem());
        if (error != null) {
            setMessage(error, false);
            return;
        }
        setMessage("Added \"" + wordField.getText().trim() + "\" to the game.", true);
        wordField.setText("");
        clueField.setText("");
        refresh();
    }

    private void deleteSelected() {
        String key = wordList.getSelectedValue();
        if (key == null) {
            setMessage("Select a word in the list first.", false);
            return;
        }
        String error = library.delete(account, key);
        setMessage(error == null ? "Deleted \"" + key + "\"." : error, error == null);
        refresh();
    }

    private void setMessage(String text, boolean good) {
        messageLabel.setForeground(good ? new Color(0x1E7B34) : new Color(0xB3261E));
        messageLabel.setText(text);
    }
}

// =====================================================================================  STATS

/**
 * STATS tab: your word statistics and your study lists.
 *
 * LESSONS APPLIED
 *   Map (Module 2 L2)            the table is a traversal of the word -> WordStat Map.
 *   Insertion sort (Module 3 L2) orders the rows (a player has only a few dozen rows).
 *   Set operations (Module 2 L2) build the study lists below; the DIFFERENCE list feeds the
 *                                 PRACTICE round, which replays exactly those words.
 */
class StatsPanel extends JPanel {

    /** One table row; sorting works on an array of these. */
    private static class StatRow {
        final String word;
        final WordStat stat;
        StatRow(String word, WordStat stat) {
            this.word = word;
            this.stat = stat;
        }
    }

    private final GameModel model;
    private final Runnable practiceAction;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Word", "Attempts", "Correct", "Accuracy"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JComboBox<String> sortByBox = new JComboBox<>(
            new String[]{"Word (A-Z)", "Attempts (fewest first)", "Accuracy (weakest first)"});
    private final JTextArea studyLists = Ui.readOnlyArea(8, 40);
    private final JButton practiceButton = Ui.button("Practice the words I still need", e -> practice());
    private final JLabel messageLabel = new JLabel(" ");

    StatsPanel(GameModel model, Runnable practiceAction) {
        this.model = model;
        this.practiceAction = practiceAction;
        setLayout(new BorderLayout(10, 8));
        setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel sortRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        sortRow.add(new JLabel("Sort by:"));
        sortRow.add(sortByBox);
        sortByBox.addActionListener(e -> refreshTable());

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setBorder(BorderFactory.createTitledBorder("Your word statistics"));
        top.add(sortRow, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(new JTable(tableModel));
        tableScroll.setPreferredSize(new Dimension(700, 160));
        top.add(tableScroll, BorderLayout.CENTER);
        add(top, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.setBorder(BorderFactory.createTitledBorder("Study lists"));
        bottom.add(new JScrollPane(studyLists), BorderLayout.CENTER);
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        buttonRow.add(practiceButton);
        buttonRow.add(messageLabel);
        bottom.add(buttonRow, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    void refresh() {
        refreshTable();
        refreshStudyLists();
    }

    private void refreshTable() {
        StatRow[] rows = new StatRow[model.getStats().size()];
        int i = 0;
        for (Map.Entry<String, WordStat> e : model.getStats().entrySet()) {   // Map traversal
            rows[i++] = new StatRow(e.getKey(), e.getValue());
        }
        Comparator<StatRow> cmp;
        switch (sortByBox.getSelectedIndex()) {
            case 1:  cmp = Comparator.comparingInt(r -> r.stat.attempts); break;
            case 2:  cmp = Comparator.comparingDouble(r -> r.stat.accuracy()); break;
            default: cmp = Comparator.comparing(r -> r.word); break;
        }
        Sorter.insertionSort(rows, cmp);                                       // Module 3, Lesson 2

        tableModel.setRowCount(0);
        for (StatRow r : rows) {
            tableModel.addRow(new Object[]{r.word, r.stat.attempts, r.stat.correct,
                                           String.format("%.0f%%", 100 * r.stat.accuracy())});
        }
    }

    private void refreshStudyLists() {
        Set<String> correct = model.getCorrectWords();
        Set<String> missed = model.getMissedWords();
        StringBuilder text = new StringBuilder();
        section(text, "Words played  (correct U missed)", SetOperations.union(correct, missed));
        section(text, "Learned after mistakes  (correct n missed)", SetOperations.intersection(correct, missed));
        section(text, "Still to practice  (missed - correct)", model.practiceWords());

        List<Integer> rounds = model.getPlayedRounds();
        if (rounds.size() >= 2) {
            int a = rounds.get(rounds.size() - 2);
            int b = rounds.get(rounds.size() - 1);
            section(text, "Result changed between rounds " + a + " and " + b + "  (symmetric difference)",
                    SetOperations.symmetricDifference(model.getRoundCorrectWords(a), model.getRoundCorrectWords(b)));
        } else {
            text.append("Result changed between your last two rounds: play two rounds to see this list.\n");
        }
        studyLists.setText(text.toString());
        studyLists.setCaretPosition(0);
        practiceButton.setEnabled(!model.practiceWords().isEmpty());
    }

    private void section(StringBuilder text, String title, Set<String> words) {
        text.append(title).append(": ").append(words.size()).append('\n');
        if (!words.isEmpty()) {
            text.append("   ").append(String.join(", ", new TreeSet<>(words))).append('\n');
        }
    }

    private void practice() {
        if (model.practiceWords().isEmpty()) {
            messageLabel.setText("Nothing to practice yet - you have no missed words left.");
            return;
        }
        messageLabel.setText(" ");
        practiceAction.run();
    }
}

/** HISTORY tab: walk through every answer with a doubly linked list (Previous / Next).
 * LESSON APPLIED: Module 1, Lesson 2 - Doubly Linked List (two-way traversal) and Stack (undo depth). */
class HistoryPanel extends JPanel {

    private final GameModel model;
    private DoublyLinkedList.Node<AnswerRecord> cursor;
    private final JLabel positionLabel = new JLabel(" ");
    private final JLabel wordLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel detailLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel resultLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel stackLabel = new JLabel(" ");
    private final JButton firstButton = Ui.button("|<  First", e -> moveToFirst());
    private final JButton prevButton = Ui.button("<  Previous", e -> move(cursor.prev()));
    private final JButton nextButton = Ui.button("Next  >", e -> move(cursor.next()));
    private final JButton lastButton = Ui.button("Last  >|", e -> moveToLast());

    HistoryPanel(GameModel model) {
        this.model = model;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(20, 30, 20, 30));

        positionLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        add(positionLabel, BorderLayout.NORTH);

        wordLabel.setFont(new Font("SansSerif", Font.BOLD, 44));
        detailLabel.setFont(new Font("SansSerif", Font.ITALIC, 20));
        resultLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        JPanel card = new JPanel(new GridLayout(3, 1, 0, 10));
        card.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        card.setBackground(new Color(0xF1EFE7));
        card.add(wordLabel);
        card.add(detailLabel);
        card.add(resultLabel);
        add(card, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        JPanel buttons = new JPanel(new GridLayout(1, 4, 8, 0));
        buttons.add(firstButton);
        buttons.add(prevButton);
        buttons.add(nextButton);
        buttons.add(lastButton);
        south.add(buttons, BorderLayout.CENTER);
        south.add(stackLabel, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    /** Starts at the newest answer (the tail of the list). */
    void refresh() {
        cursor = model.getHistory().last();
        showCurrent();
    }

    private void moveToFirst() {
        move(model.getHistory().first());        // head of the list
    }

    private void moveToLast() {
        move(model.getHistory().last());         // tail of the list
    }

    private void move(DoublyLinkedList.Node<AnswerRecord> node) {
        if (node != null) {
            cursor = node;
            showCurrent();
        }
    }

    private void showCurrent() {
        stackLabel.setText("History is a doubly linked list (" + model.getHistory().size()
                           + " nodes). Undo stack depth: " + model.getUndoDepth() + " (last answer is on top).");
        boolean has = cursor != null;
        firstButton.setEnabled(has && cursor.prev() != null);
        prevButton.setEnabled(has && cursor.prev() != null);
        nextButton.setEnabled(has && cursor.next() != null);
        lastButton.setEnabled(has && cursor.next() != null);
        if (!has) {
            positionLabel.setText("No answers yet. Play a few words first.");
            wordLabel.setText(" ");
            detailLabel.setText(" ");
            resultLabel.setText(" ");
            return;
        }
        int index = 1;                                     // count the nodes before the cursor via prev()
        for (DoublyLinkedList.Node<AnswerRecord> n = cursor.prev(); n != null; n = n.prev()) {
            index++;
        }
        AnswerRecord r = cursor.getData();
        positionLabel.setText("Answer " + index + " of " + model.getHistory().size() + "   (round " + r.round() + ")");
        wordLabel.setText(r.entry().word().toUpperCase());
        detailLabel.setText("Clue: " + r.entry().clue()
                            + (r.timedOut() ? "" : "   |   You typed: \"" + r.guess() + "\""));
        resultLabel.setText(r.correct() ? "Correct" : (r.timedOut() ? "Time's up" : "Incorrect"));
        resultLabel.setForeground(r.correct() ? new Color(0x1E7B34) : new Color(0xB3261E));
    }
}
