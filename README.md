# SpellingGame

A desktop spelling and vocabulary game written in Java (Swing and AWT). Each round shows a clue and a set of scrambled letters; type the word before the 30-second timer runs out. Players log in, earn points and compete on a leaderboard.

The project is also a course exercise: every data structure and algorithm from the course modules is used only where a feature of the game needs it. See [LESSONS_APPLIED.txt](LESSONS_APPLIED.txt).

## Features

- **Word puzzles**: 67 words in 3 categories (Animals, Countries, Java Terms) and 3 levels (by word length).
- **Hints, skip and undo**: reveal a letter, send a word to the back of the round, or reverse your last answer.
- **Accounts**: log in or register; passwords are stored only as salted PBKDF2-SHA256 hashes.
- **Leaderboard**: 9 boards (every category at every level), your best round, and your rank.
- **Statistics and practice**: accuracy per word, study lists, and a practice round made of the words you missed.
- **History**: step through every answer with Previous and Next.
- **Library**: browse and search the words. Only an administrator account can add or delete words.
- **Persistence**: accounts, scores and library changes are saved in a database file.

## Requirements

- Java 16 or newer (the code uses records)
- No other libraries

## Build and run

```
javac *.java
java SpellingGame
```

Run the automated tests with:

```
java Tests
```

**First start:** the game asks you to create the administrator account. After that, players log in or press Register. Everything is saved in `spellinggame.db` in the folder where you start the game. Use `java -Dspellinggame.db=path/to/file.db SpellingGame` to keep it somewhere else, or delete the file to reset everything.

## How to play

| Control | Effect |
|---|---|
| Answer box + Enter, or SUBMIT | Check the answer (not case sensitive) |
| HINT | Reveal one more letter (costs 2 points) |
| SKIP | Send the word to the back of the round |
| UNDO | Reverse your last answer (current round only) |
| Click the letter tiles | Shuffle the letters |
| Escape | Clear the answer box |
| Category / Level buttons | Start a new round |

**Scoring:** a correct word earns `10 x level + (seconds left / 3) - 2 x hints`, with a minimum of 1 point. Wrong answers and time-outs earn nothing. A round has up to 10 words; finishing one saves its score to the leaderboard.

## The tabs

| Tab | What it is for |
|---|---|
| Play | The game |
| Leaderboard | Best scores of all players, one board per category and level |
| Stats | Your word statistics and study lists; start a practice round |
| History | Browse your answers |
| Library | Search the word list; administrators can add and delete words |

## Project files

| File | Contents |
|---|---|
| `SpellingGame.java` | Start-up, login, window, tabs, log out |
| `LoginDialog.java` | Login and administrator-setup window |
| `Database.java` | Accounts, password hashing, scores, library changes |
| `GamePanel.java` | The Play tab and its listener |
| `GameModel.java` | Rounds, queue, scoring, undo, statistics, practice |
| `WordData.java` | Word entries, the word bank, statistics and answer records |
| `DataStructures.java` | Stack, circular queue/deque, doubly linked list, AVL tree, hash table |
| `Algorithms.java` | Linear and binary search, merge and insertion sort, set operations |
| `GraphicsParts.java` | Letter tiles, timer bar, small UI helpers |
| `TabPanels.java` | Leaderboard, Stats, History and Library tabs |
| `Tests.java` | Automated tests |

All files are in the default package, so `javac *.java` is all you need. `SpellingGame_AllCode.txt` contains all the source in a single file for copying.

## Customizing

- **Add words**: use the Library tab as an administrator, or add a row to the `DATA` table in `WordData.java`.
- **Change the rules**: `TIME_LIMIT_MS` in `GamePanel.java`, `ROUND_SIZE` and the points formula in `GameModel.java`.
- **Add a category**: add it to `WordBank.CATEGORIES` and give it words for all three levels.

## Limitations

- Statistics and history last only for the current login session; scores, accounts and library changes are saved.
- The database is a text file, not SQL, and is meant for one running copy of the game.
- There is no password reset, account deletion or login lockout.
- The Library shows every word and clue to all players.
- The login window, countdown timer and dialogs were not tested in a live window during development; the model, data structures and database are covered by `java Tests`.
