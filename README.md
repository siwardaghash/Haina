# LUDO • Code Quest – Team HAINA

**Software Engineering & SQA, University of Haifa, 2026**

**Team:** Lady Shannan, Joelle Naoum, Siwar Daghash, Layan Abu Rabea

**Repository:** [https://github.com/siwardaghash/Haina](https://github.com/siwardaghash/Haina)

## HOW TO RUN

- Requires Java 19 (JDK/JRE 19, as in the course guide); newer versions also work.
- Double-click `Haina.jar`, or from a terminal: `java -jar Haina.jar`
- From Eclipse: run `controller.Main` (Run As → Java Application).

## GAME FEATURES

- **Game Modes:** Classic Mode and 2 vs 2 Team Mode.
- **Bot Mode:** Play with computer-controlled players. Human and bot players can participate in the same game.
- **Difficulty Levels:** Easy, Medium and Hard, with different question difficulty and dice behavior.
- **Question System:** Answer educational questions during gameplay.
- **Special Squares:** Surprise events, protected squares, captures and Double Blocks.
- **Game History:** View completed games, player rankings and results.
- **Scoreboard:** Track player performance and game statistics.
- **Trophy Cabinet:** Earn achievements through gameplay and view each player's trophy collection.
- **Learning Statistics:** Track lifetime correct answers, incorrect answers, total answers and accuracy for each player across games.
- **Question Wizard (Admin):** Administrator login, then manage the question bank: neon question cards, difficulty filters (All / Easy / Medium / Hard) with counts, live search by text or ID, and add / edit / delete. The add/edit form uses difficulty pills and a click-to-mark correct answer, highlights empty fields before saving, and confirms every change with a short on-screen message.
- **Neon Visual Design:** All screens share one animated neon theme (dark animated background, glowing buttons, neon pop-ups and scrollbars).
- **How to Play:** Interactive guide covering game setup, turns, dice, questions, surprises, team mode and Bot Mode.

## DATA FILES

On the first start, a `data` folder is created next to the JAR.

- `data/history.csv` – game history, in the course template's exact columns (SRS DC-2).
- `data/questions.dat` – question bank: the XML of SRS DC-7, stored encrypted (CR-1). A starting bank is packed inside the JAR and copied here on the first start.
- `data/admin.xml` – administrator accounts for the question wizard (passwords stored as hashes). Not in GitHub. A team member adds an account with `controller.CreateAdmin` (run from Eclipse).
- `data/achievements.csv` – earned trophies, including player name, achievement and award date.
- `data/question-performance.csv` – per-game question performance for each player, including correct and incorrect answers. Lifetime learning statistics are calculated from these records.

## DESIGN PATTERNS

- **MVC (Model–View–Controller):** Separates game logic, user interface and application control.
- **Singleton:** `AppController` provides centralized application control and screen navigation.
- **Observer:** `Game` is the subject of the Observer pattern (`GameObserver`). The board screen observes the game and updates its displayed state.
- **Factory Method:** Encapsulates dice creation through a creator hierarchy. Concrete creators instantiate the appropriate dice implementations, while the game uses the creation abstraction instead of directly constructing concrete dice objects.
- **Template Method:** `NeonScreen` is an abstract base class for the game's screens. Its final template methods (`paintComponent`, `addNotify`, `removeNotify`) fix the order of every screen's painting and lifecycle: start the animation timer, paint the background, paint the extras, stop the timer. Each screen fills in only the hook methods it needs (`paintBackground`, `paintExtras`, `onTick`, `onShown`, `onHidden`). Used by 8 screens: Opening, Game Setup, Game Board, End Game, Team End Game, Game History, How to Play and the Question Wizard.
## PACKAGES (MVC)

- **model** – game rules and data: `Board`, `Piece`, `Game`, `Question`, `QuestionBank`, `GameHistory`, `SysData`, `QuestionPerformance`, and dice-related classes.

- **view** – Swing screens and components:`NeonScreen` (Template Method base class), opening, setup, board, end of game, history, How to Play, question wizard, Trophy Cabinet and Learning Stats dashboard.

- **controller** – application and game coordination: `AppController` (Singleton, switches screens), `GameController`, `AdminController`, `HistoryController`, `Main` (program entry point), and `CreateAdmin` (team tool).

Every player action goes view → controller → model; the view only reads the model.

## BUILDING THE JAR

- In a terminal, from the project folder: `sh build-jar.sh`
- The result is `dist/Haina.jar` (Main-Class `controller.Main`, compiled for Java 19).
