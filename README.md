# LUDO • Code Quest – Team HAINA

**Software Engineering & SQA, University of Haifa, 2026**

**Team:** Lady Shannan, Joelle Naoum, Siwar Daghash, Layan Abu Rabea

**Repository:** [Haina GitHub Repository](https://github.com/siwardaghash/Haina)

HAINA is a Java Swing adaptation of Ludo that combines strategic board gameplay with educational questions, computer-controlled opponents, and optional visual and gameplay assistance features.

## HOW TO RUN

### Requirements
- Java JDK 19 (the project's target Java version).
- Eclipse IDE for development.
- No external Java libraries are required to run the application.

### Running from Eclipse
1. Clone or download the Haina repository.
2. Import the project into Eclipse using **File → Import → Existing Projects into Workspace**.
   Ensure the project uses JDK 19 and the project root is the working directory.
3. Open `src/controller/Main.java`.
4. Right-click → Run As → Java Application.

### Running the JAR
If a runnable `Haina.jar` has already been built:
- Double-click `Haina.jar`, or
- Run `java -jar Haina.jar` from a terminal.

The application uses a `data` directory for game history, questions, achievements, and learning statistics.

## GAME FEATURES

- **Game Modes:** Classic Mode and 2 vs 2 Team Mode.
- **Bot Mode:** Play with computer-controlled players. Human and bot players can participate in the same game, with at most three bots and at least one human player. Bots automatically roll dice, choose legal moves, answer questions, and handle surprise events.
- **Difficulty Levels:** Easy, Medium and Hard, with different question difficulty and dice behavior.
- **Question System:** Answer educational questions during gameplay.
- **Special Squares:** Surprise events, protected squares, captures and Double Blocks.
- **Game History:** View completed games, player rankings and results.
- **Scoreboard:** Track player performance and game statistics.
- **Trophy Cabinet:** Earn achievements through gameplay and view each player's trophy collection.
- **Learning Statistics:** Track each player's lifetime correct answers, incorrect answers, total answers, and overall accuracy. Includes an animated neon accuracy bar matching the Trophy Cabinet design. Players can click the Correct, Incorrect, or Total Answers cards to review their saved questions, selected answers, difficulty levels, and game IDs. Incorrect answers include a Show Correct Answer option.
- **Question Wizard (Admin):** Administrator login, then manage the question bank: neon question cards, difficulty filters (All / Easy / Medium / Hard) with counts, live search by text or ID, and add / edit / delete. The add/edit form uses difficulty pills and a click-to-mark correct answer, highlights empty fields before saving, and confirms every change with a short on-screen message.
- **Neon Visual Design:** All screens share one animated neon theme (dark animated background, glowing buttons, neon pop-ups and scrollbars).
- **How to Play:** Interactive guide covering game setup, turns, dice, questions, surprises, team mode and Bot Mode.

## BONUS FEATURES

### Smart Move Assistant

An optional, heuristic-based gameplay assistant helps human players choose a strategic legal move without making the move for them.

1. Roll the dice and wait until the game requests a pawn selection.
2. Click **Suggest Move** when multiple legal moves are available.
3. Look for the golden pawn highlight, **BEST MOVE** badge, and highlighted predicted landing position.
4. Read the strategic explanation and select the recommended pawn or any other legal pawn.

- Reuses the existing bot decision-making algorithm through `MoveAdvisor` and `GameController`.
- Explains relevant considerations such as castle exits, captures, protected squares, home-path progression, and potential risks.
- Clears recommendations after player actions and disables assistance during bot turns, animations, questions, and surprise-target selection.
- Supports Classic Mode, 2 vs 2 Team Mode, and all three difficulty levels.
- Does not alter the game state or legal-move rules when a recommendation is requested.

The recommendation is heuristic, not a guarantee of an optimal move.

### Dice Customization

Select **Customize Dice** from the main menu to personalize the appearance of the STEP die.

| Style | Appearance |
| --- | --- |
| Classic | Light, traditional design (default) |
| Neon | Purple neon theme |
| Royal Gold | Dark gold theme |
| Galaxy | Blue and violet theme |
| Emerald | Green theme |
| Rose | Pink theme |

- Select a style and use **Animate Preview** to preview the dice animation.
- Click **Apply Style** to save the selection, or **Reset to Default** and apply to restore Classic.
- Preferences are stored locally through Java Preferences and retained between sessions when saving succeeds.
- BOOST and ULTRA dice retain their distinct appearances. Pawn designs, dice probabilities, movement calculations, and gameplay rules remain unchanged.

## DATA FILES

Game data is stored in the `data` directory. When running from Eclipse, use the project root as the working directory. When launched from a JAR without an existing data directory in the working location, the application can use a `data` folder next to the JAR.

- `data/history.csv` – game history, in the course template's exact columns (SRS DC-2).
- `data/questions.dat` – question bank: the XML of SRS DC-7, stored encrypted (CR-1). A starting bank is packed inside the JAR and copied here on the first start.
- `data/admin.xml` – administrator accounts for the question wizard (passwords stored as hashes). Not in GitHub. A team member adds an account with `controller.CreateAdmin` (run from Eclipse).
- `data/achievements.csv` – earned trophies, including player name, achievement and award date.
- `data/question-performance.csv` – per-game question performance for each player, including correct and incorrect answers. Lifetime learning statistics are calculated from these records.
- `data/question-answer-details.dat` – encrypted history of individual question answers, including game IDs, player names, question details, selected answers, and correct answers. Records are saved automatically when a game is completed.

Dice appearance preferences are stored separately from game data using Java Preferences (`DiceAppearance`), rather than in the shared `data` directory.

### Shared Game Data

Completed game results are stored locally in the `data` directory.

The team shares starting game data through GitHub, including game history, achievements, question performance, and encrypted question-answer details.

New gameplay results are not synchronized automatically. To share updated results, a team member must commit and push the modified data files, and the other members must pull the changes.

The administrator file (`data/admin.xml`) remains local and is excluded from GitHub for security.

## DESIGN PATTERNS

- **MVC (Model–View–Controller):** Separates game logic, user interface and application control.
- **Singleton:** `AppController` manages application control and screen navigation, while `SysData` provides a single access point for the game's data files.
- **Observer:** `Game` notifies registered `GameObserver` implementations when its state changes. The board screen updates the interface, while `HistoryRecorder` automatically saves completed game results, player question performance, encrypted answer details, and achievements.
- **Factory Method:** Encapsulates dice creation through a creator hierarchy. Concrete creators instantiate the appropriate dice implementations, while the game uses the creation abstraction instead of directly constructing concrete dice objects.
- **Template Method:** `NeonScreen` is an abstract base class for the game's screens. Its final template methods (`paintComponent`, `addNotify`, `removeNotify`) fix the order of every screen's painting and lifecycle: start the animation timer, paint the background, paint the extras, stop the timer. Each screen fills in only the hook methods it needs (`paintBackground`, `paintExtras`, `onTick`, `onShown`, `onHidden`). Used by screens including Opening, Game Setup, Game Board, End Game, Team End Game, Game History, How to Play, Question Wizard, and Dice Customization.
- **Strategy:** `GameModeStrategy` defines mode-specific behavior. `ClassicModeStrategy` and `TeamModeStrategy` implement teammate checks, game-over conditions, winning-team calculation, and end-game messages. `Game` selects the appropriate strategy for the configured mode and delegates these decisions to it.


## PACKAGES (MVC)

- **model** – Game rules and data management: `Board`, `Piece`, `Game`, `Question`, `QuestionBank`, `GameHistory`, `SysData`, `QuestionPerformance`, `QuestionPerformanceTracker`, `QuestionAnswerDetail`, `QuestionAnswerDetailStore`, `Bot`, `MoveAdvisor`, `GameModeStrategy`, `ClassicModeStrategy`, `TeamModeStrategy`, and dice-related classes. Handles game logic, statistics, and encrypted question-answer storage.

- **view** – Java Swing screens and UI components: `NeonScreen` (Template Method), Opening Screen, Game Setup, Game Board, End Game, Game History, How to Play, Question Wizard, `TrophyCabinet`, `LearningStatsPanel`, `QuestionHistoryDialog`, `BoardCanvas`, `DiceView`, `DiceCustomizationScreen`, `DiceStyle`, and `DiceAppearance`.

- **controller** – Application and game coordination: `AppController` (Singleton), `GameController` (game actions and move recommendations), `AdminController`, `HistoryController`, `HistoryRecorder`, `Main` (program entry point), and `CreateAdmin` (team tool).

The application follows MVC: player actions pass from view → controller → model, while views read model state for rendering. The Observer pattern enables automatic UI updates and completed-game result recording.

## TESTING AND QUALITY ASSURANCE

### Automated Testing

The project uses JUnit 5. Existing test classes cover dice rules, movement, captures, Double Blocks, special squares, bots, Team Mode, game configuration, achievements, question performance, history recording, and design-pattern behavior.

`MoveAdvisorTest` adds nine automated tests covering legal recommendations, different difficulty levels, preservation of game state, bot-turn restrictions, strategic explanations, pending questions, Team Mode, and invalid input. All nine tests passed in Eclipse with zero errors and failures.

### Running the Tests in Eclipse

1. Import the project and ensure JUnit 5 is available in the build path.
2. Expand the `test` source folder.
3. Right-click a test class or the test source folder.
4. Select **Run As → JUnit Test**.
5. Review the results for errors or failures.

### Manual Testing

Manual verification complements automated tests, especially for Swing UI features. The Smart Move Assistant's visual highlights and recommendation messages were checked in gameplay, and the Dice Customization screen was opened successfully after resolving a preview integration issue.

For release regression checks, verify style selection, animated previews, preference persistence after restart, reset behavior, distinct BOOST/ULTRA appearances, normal dice movement, bot turns, Team Mode, and history saving. Dice Customization is tested manually; no dedicated automated dice-customization tests are required to run the application.

## BUILDING THE JAR

The project includes `build-jar.sh` for creating a runnable JAR.

On a compatible macOS development environment:

1. Install JDK 19.
2. Ensure `data/questions.dat` exists.
3. Open a terminal in the project directory.
4. Run `sh build-jar.sh`.

The resulting file is `dist/Haina.jar`, with `controller.Main` as its entry point.

The script targets Java 19 and uses macOS-specific Java discovery. On Windows, use Eclipse to run the application or adapt the build script for the Windows environment.
