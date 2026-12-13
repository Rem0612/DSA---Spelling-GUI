// ===== SpellingGame.java =====
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Driver: opens the database, asks the player to log in, then shows the game window.
 *
 *   Play         the spelling game        (queue, stack, deque, Map, Set - Modules 1 and 2)
 *   Leaderboard  everybody's best scores  (Map, merge sort, linear search - Modules 2 and 3)
 *   Stats        your statistics          (Map, insertion sort, Set operations - practice round)
 *   History      every answer you gave    (doubly linked list, stack - Module 1)
 *   Library      the word list            (AVL tree, hash table, binary search - Modules 2 and 3);
 *                                          only an ADMINISTRATOR account can add or delete words
 *
 * See LESSONS_APPLIED.txt for the full list of lessons and where each one is used.
 */
public class SpellingGame {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Database database;
            try {
                database = Database.openDefault();
                database.applyWordChanges();               // library words added or deleted earlier
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null, "The database could not be opened:\n" + e.getMessage(),
                                              "Spelling Game", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!database.hasAdmin()) {
                LoginDialog.createAdmin(database);         // first run: create the administrator
            }
            startSession(database);
        });
    }

    /** Log in, then build a fresh game for that player. Logging out comes back here. */
    private static void startSession(Database database) {
        Account account = LoginDialog.ask(database);
        if (account == null) {
            System.exit(0);                                // the login window was closed
        }

        GameModel model = new GameModel();                 // every login starts a new game session
        GamePanel play = new GamePanel(model, database, account);
        LeaderboardPanel leaderboard = new LeaderboardPanel(database, account);
        HistoryPanel history = new HistoryPanel(model);
        LibraryPanel library = new LibraryPanel(new LibraryModel(database), account);

        JTabbedPane tabs = new JTabbedPane();
        StatsPanel stats = new StatsPanel(model, () -> {   // "Practice the words I still need"
            if (play.startPractice()) {
                tabs.setSelectedComponent(play);
            }
        });
        tabs.addTab("Play", play);
        tabs.addTab("Leaderboard", leaderboard);
        tabs.addTab("Stats", stats);
        tabs.addTab("History", history);
        tabs.addTab("Library", library);
        tabs.setPreferredSize(new Dimension(840, 600));

        // a ChangeListener (AWT/Swing event) refreshes the tab that was just opened
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected == play) {
                play.resumeTimer();                        // the countdown only runs on the Play tab
            } else {
                play.pauseTimer();
            }
            if (selected == leaderboard) {
                leaderboard.refresh();
            } else if (selected == stats) {
                stats.refresh();
            } else if (selected == history) {
                history.refresh();
            } else if (selected == library) {
                library.refresh();
            }
        });

        JFrame frame = new JFrame("Spelling and Vocabulary Game");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(new EmptyBorder(4, 12, 4, 12));
        String role = (account.role() == Role.ADMIN) ? "Administrator" : "Player";
        bar.add(new JLabel("Logged in as " + account.username() + "  (" + role + ")"), BorderLayout.WEST);
        JButton logout = new JButton("Log out");
        logout.addActionListener(e -> {
            play.pauseTimer();
            frame.dispose();
            startSession(database);
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.add(logout);
        bar.add(right, BorderLayout.EAST);

        frame.getContentPane().add(bar, BorderLayout.NORTH);
        frame.getContentPane().add(tabs, BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
