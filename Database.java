// ===== Database.java =====
// =====================================================================================
// Database.java - accounts, passwords, leaderboard scores and library changes.
//
//   Role            PLAYER or ADMIN (only an ADMIN may add or delete library words)
//   Account         username + role + salt + password HASH (the password itself is never stored)
//   ScoreEntry      one finished round: player, category, level, score, ...
//   PasswordHasher  salted PBKDF2-HMAC-SHA256 (built into Java: javax.crypto)
//   Database        a small file database (spellinggame.db) saved after every change
//
// LESSON APPLIED: Module 3, Lesson 3 (Hashing) - Database keeps its accounts in a
// ChainedHashTable, so a login is a single O(1) lookup by username.
// Password hashing is a cryptographic use of the same idea: a one-way hash function.
// =====================================================================================
import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

enum Role { PLAYER, ADMIN }

record Account(String username, Role role, int iterations, byte[] salt, byte[] hash) {
}

record ScoreEntry(String username, String category, int level, int score, int correct, int total, long timeMillis) {
}

/**
 * Why not store the password? If the file is ever copied, nobody can read the passwords.
 * We store only hash = PBKDF2(password, salt):
 *   - SALT: 16 random bytes per account, so two players with the same password get different
 *           hashes and pre-computed tables are useless.
 *   - ITERATIONS: the hash is repeated 120,000 times to make guessing every password slow.
 * To log in, we hash the typed password with the stored salt and compare the two hashes.
 */
class PasswordHasher {
    static final int ITERATIONS = 120_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    static byte[] newSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return salt;
    }

    static byte[] hash(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing is not available on this computer", e);
        } finally {
            spec.clearPassword();
        }
    }

    static boolean matches(char[] password, Account account) {
        byte[] attempt = hash(password, account.salt(), account.iterations());
        return MessageDigest.isEqual(attempt, account.hash());     // constant-time comparison
    }
}

class Database {

    /** Outcome of login/register: an account, or the reason it failed. */
    static class AuthResult {
        final Account account;
        final String error;
        private AuthResult(Account account, String error) {
            this.account = account;
            this.error = error;
        }
        static AuthResult ok(Account a)      { return new AuthResult(a, null); }
        static AuthResult fail(String error) { return new AuthResult(null, error); }
    }

    private static final String NAME_RULE = "[A-Za-z0-9_]{3,16}";
    private static final byte[] DUMMY_SALT = new byte[16];

    private final Path file;
    private final ChainedHashTable<String, Account> accounts = new ChainedHashTable<>(101);
    private final List<ScoreEntry> scores = new ArrayList<>();
    private final List<String[]> wordAdds = new ArrayList<>();                 // {category, word, clue}
    private final Set<String> wordRemovals = new LinkedHashSet<>();            // built-in words deleted
    private int skippedLines;

    Database(Path file) {
        this.file = file.toAbsolutePath();
        load();
    }

    /** The default database lives in the folder you start the game from (override: -Dspellinggame.db=path). */
    static Database openDefault() {
        return new Database(Paths.get(System.getProperty("spellinggame.db", "spellinggame.db")));
    }

    Path getFile()        { return file; }
    int getSkippedLines() { return skippedLines; }

    // =====================================================================  accounts

    boolean hasAdmin() {
        for (Account a : accounts.values()) {
            if (a.role() == Role.ADMIN) {
                return true;
            }
        }
        return false;
    }

    int accountCount() {
        return accounts.size();
    }

    AuthResult register(String username, char[] password, Role role) {
        String name = (username == null) ? "" : username.trim();
        if (!name.matches(NAME_RULE)) {
            return AuthResult.fail("Username must be 3-16 letters, digits or underscores.");
        }
        if (password.length < 6 || password.length > 64) {
            return AuthResult.fail("Password must be 6 to 64 characters.");
        }
        String key = name.toLowerCase();
        if (accounts.containsKey(key)) {                           // hash-table lookup
            return AuthResult.fail("That username is already taken.");
        }
        byte[] salt = PasswordHasher.newSalt();
        Account account = new Account(name, role, PasswordHasher.ITERATIONS, salt,
                                      PasswordHasher.hash(password, salt, PasswordHasher.ITERATIONS));
        accounts.put(key, account);
        try {
            save();
        } catch (UncheckedIOException e) {
            accounts.remove(key);                                  // do not keep an account we could not save
            throw e;
        }
        return AuthResult.ok(account);
    }

    AuthResult login(String username, char[] password) {
        String key = (username == null) ? "" : username.trim().toLowerCase();
        Account account = accounts.get(key);                       // ONE hash lookup instead of a scan
        if (account == null) {
            PasswordHasher.hash(password, DUMMY_SALT, PasswordHasher.ITERATIONS);   // same effort either way
            return AuthResult.fail("Wrong username or password.");
        }
        return PasswordHasher.matches(password, account)
               ? AuthResult.ok(account)
               : AuthResult.fail("Wrong username or password.");
    }

    // =====================================================================  leaderboard scores

    void addScore(ScoreEntry entry) {
        scores.add(entry);
        try {
            save();
        } catch (UncheckedIOException e) {
            scores.remove(scores.size() - 1);
            throw e;
        }
    }

    /** All finished rounds for one category and level, oldest first. */
    List<ScoreEntry> scoresFor(String category, int level) {
        List<ScoreEntry> result = new ArrayList<>();
        for (ScoreEntry e : scores) {
            if (e.category().equals(category) && e.level() == level) {
                result.add(e);
            }
        }
        return result;
    }

    // =====================================================================  library changes

    /** Remembers a word added by an administrator (so it is there next time). */
    void recordWordAdded(WordEntry entry) {
        wordAdds.removeIf(row -> row[1].equalsIgnoreCase(entry.word()));
        wordAdds.add(new String[]{entry.category(), entry.word(), entry.clue()});
        save();
    }

    /** Remembers a deleted word: a custom word just disappears, a built-in word is marked removed. */
    void recordWordRemoved(String word) {
        boolean wasCustom = wordAdds.removeIf(row -> row[1].equalsIgnoreCase(word));
        if (!wasCustom) {
            wordRemovals.add(word.toLowerCase());
        }
        save();
    }

    List<String[]> getWordAdds()      { return new ArrayList<>(wordAdds); }
    Set<String> getWordRemovals()     { return new LinkedHashSet<>(wordRemovals); }

    /** Applies the saved library changes on top of the built-in word list (call once at start-up). */
    void applyWordChanges() {
        for (String word : wordRemovals) {
            WordBank.remove(word);
        }
        for (String[] row : wordAdds) {
            WordBank.add(new WordEntry(row[1], row[2], row[0]));
        }
    }

    // =====================================================================  the file

    private static String encode(String s) {
        return s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n").replace("\r", "");
    }

    private static String decode(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                out.append(next == 'p' ? '|' : next == 'n' ? '\n' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (!parse(line)) {
                    skippedLines++;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    private boolean parse(String line) {
        String[] p = line.split("\\|", -1);
        try {
            switch (p[0]) {
                case "ACCOUNT":
                    accounts.put(p[1].toLowerCase(), new Account(p[1], Role.valueOf(p[2]), Integer.parseInt(p[3]),
                            Base64.getDecoder().decode(p[4]), Base64.getDecoder().decode(p[5])));
                    return true;
                case "SCORE":
                    scores.add(new ScoreEntry(p[1], decode(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                            Integer.parseInt(p[5]), Integer.parseInt(p[6]), Long.parseLong(p[7])));
                    return true;
                case "WORD+":
                    wordAdds.add(new String[]{decode(p[1]), decode(p[2]), decode(p[3])});
                    return true;
                case "WORD-":
                    wordRemovals.add(decode(p[1]));
                    return true;
                default:
                    return false;
            }
        } catch (RuntimeException e) {                             // bad number, missing field, ...
            return false;
        }
    }

    private void save() {
        List<String> lines = new ArrayList<>();
        lines.add("# Spelling Game database. Passwords are stored only as salted PBKDF2 hashes.");

        Account[] sorted = accounts.values().toArray(new Account[0]);
        Sorter.mergeSort(sorted, Comparator.comparing(a -> a.username().toLowerCase()));   // tidy file
        Base64.Encoder b64 = Base64.getEncoder();
        for (Account a : sorted) {
            lines.add("ACCOUNT|" + a.username() + "|" + a.role() + "|" + a.iterations() + "|"
                      + b64.encodeToString(a.salt()) + "|" + b64.encodeToString(a.hash()));
        }
        for (ScoreEntry s : scores) {
            lines.add("SCORE|" + s.username() + "|" + encode(s.category()) + "|" + s.level() + "|" + s.score()
                      + "|" + s.correct() + "|" + s.total() + "|" + s.timeMillis());
        }
        for (String[] row : wordAdds) {
            lines.add("WORD+|" + encode(row[0]) + "|" + encode(row[1]) + "|" + encode(row[2]));
        }
        for (String word : wordRemovals) {
            lines.add("WORD-|" + encode(word));
        }

        try {
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);      // write a temp file first ...
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);   // ... then swap it in
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save " + file, e);
        }
    }
}
