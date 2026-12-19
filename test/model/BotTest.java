package model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus: the computer player (SRS 2.6). Unit tests of the class {@link Bot}.
 * UT-BT-05..07 are also the white-box cases WB-BT-1, WB-BT-2 and the case that completes branch coverage of chooseAnswer.
 */
class BotTest {

    @Test @DisplayName("UT-BT-01: the bot captures when it can")
    void botPrefersACapture() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        Piece red = f.piece(0, 0), green = f.piece(1, 0);
        int p = -1, q = -1;
        for (p = f.regularRun(red, 2, 3); ; p = f.regularRun(red, p + 1, 3)) { q = f.sameSquare(green, red, p + 3); if (q > 0) break; }
        f.put(0, 0, p);
        f.put(1, 0, q);
        f.put(0, 1, f.regularRun(f.piece(0, 1), p + 15, 3));
        f.roll(3);
        assertEquals(0, new Bot(new Random(1)).choosePiece(f.game));
    }

    @Test @DisplayName("UT-BT-02: the bot brings a piece into Finish Home when it can")
    void botPrefersFinishing() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        int star = f.find(f.piece(0, 0), Board.SquareType.PROTECTION, 8);
        f.put(0, 0, star - 4);                               // the other piece would land on a protected square
        f.put(0, 2, f.piece(0, 2).getFinishProgress() - 4);
        f.roll(4);
        assertEquals(2, new Bot(new Random(1)).choosePiece(f.game));
    }

    @Test @DisplayName("UT-BT-03: the bot answers: right or wrong, always one of the four answers")
    void botAnswersWithinRange() {
        Question q = new Question("e1", "easy", "?", new String[]{"a", "b", "c", "d"}, 2);
        Random alwaysRight = new Random() { private static final long serialVersionUID = 1L; @Override public double nextDouble() { return 0.0; } };
        Random alwaysWrong = new Random(5) { private static final long serialVersionUID = 1L; @Override public double nextDouble() { return 0.99; } };
        assertEquals(2, new Bot(alwaysRight).chooseAnswer(q));
        for (int i = 0; i < 50; i++) {
            int a = new Bot(alwaysWrong).chooseAnswer(q);
            assertTrue(a >= 0 && a <= 3 && a != 2);
        }
    }


@Test
@DisplayName("UT-BT-04: automated games finish with legal moves (Easy, Medium, Hard)")
void botGamesFinishWithLegalMoves() {
    for (Difficulty d : Difficulty.values()) {
        for (int seed = 0; seed < 10; seed++) {

            List<GameConfig.PlayerSetup> ps = Arrays.asList(
                new GameConfig.PlayerSetup(
                    "A", PlayerColor.RED, true),
                new GameConfig.PlayerSetup(
                    "B", PlayerColor.GREEN, true),
                new GameConfig.PlayerSetup(
                    "C", PlayerColor.BLUE, false)
            );

            Game g = new Game(
                new GameConfig(d, ps),
                new Board(d, new Random(seed)),
                new Random(seed)
            );

            g.setQuestionBank(Fixture.questionBank());

            Bot bot = new Bot(new Random(seed));

            for (int t = 0; t < 200000 && !g.isGameOver(); t++) {

                if (g.getPendingQuestion() != null) {
                    g.answerQuestion(
                        bot.chooseAnswer(g.getPendingQuestion()));

                } else if (g.isAwaitingSurpriseTarget()) {
                    int[] tg = bot.chooseSurpriseTarget(g);
                    assertNotNull(tg);
                    g.selectSurpriseTarget(tg[0], tg[1]);

                } else if (g.isAwaitingPiece()) {
                    int i = bot.choosePiece(g);
                    assertTrue(g.canMove(i));
                    g.move(i);

                } else {
                    g.roll();
                }
            }

            assertTrue(g.isGameOver(), d + " seed " + seed);
        }
    }
}

    // ------------------------------------------------------------------ chooseAnswer (white-box WB-BT-1 / WB-BT-2)

    /** A Random whose nextDouble and nextInt return fixed values, so the bot's "luck" is known. */
    private static Random fixed(double nextDouble, int nextInt) {
        return new Random() {
            private static final long serialVersionUID = 1L;
            @Override public double nextDouble() { return nextDouble; }
            @Override public int nextInt(int bound) { return nextInt; }
        };
    }

    private static Question question(String level, int correct) {
        return new Question(level + "1", level, "Which answer is right?", new String[]{"A", "B", "C", "D"}, correct);
    }

    @Test @DisplayName("UT-BT-05 / WB-BT-1: Easy question, luck 0.10 < 0.80: the bot gives the correct answer")
    void easyQuestionAnsweredCorrectly() {
        assertEquals(2, new Bot(fixed(0.10, 0)).chooseAnswer(question("easy", 2)));
    }

    @Test @DisplayName("UT-BT-06 / WB-BT-2: Hard question, luck 0.90 >= 0.45, wrong pick 1 >= correct 1: the bot answers 2")
    void hardQuestionWrongAnswerSkipsTheCorrectOne() {
        assertEquals(2, new Bot(fixed(0.90, 1)).chooseAnswer(question("hard", 1)));
    }

    @Test @DisplayName("UT-BT-07: Medium question, luck 0.95 >= 0.60, wrong pick 0 < correct 2: the bot answers 0")
    void mediumQuestionWrongAnswerBelowTheCorrectOne() {
        assertEquals(0, new Bot(fixed(0.95, 0)).chooseAnswer(question("medium", 2)));
    }

    @Test @DisplayName("UT-BT-08: the chance limits are 0.80 / 0.60 / 0.45 (just below: right, exactly on it: wrong)")
    void chanceBoundariesPerLevel() {
        String[] levels = {"easy", "medium", "hard"};
        double[] limits = {0.80, 0.60, 0.45};
        for (int i = 0; i < 3; i++) {
            assertEquals(3, new Bot(fixed(limits[i] - 0.0001, 0)).chooseAnswer(question(levels[i], 3)), levels[i] + " just below");
            assertNotEquals(3, new Bot(fixed(limits[i], 0)).chooseAnswer(question(levels[i], 3)), levels[i] + " on the limit");
        }
    }

    // ------------------------------------------------------------------ choosePiece

    @Test @DisplayName("UT-BT-09: no piece can move (all in the castle, roll 3): the bot returns -1")
    void noMovablePieceReturnsMinusOne() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        f.roll(3);
        assertEquals(-1, new Bot(new Random(1)).choosePiece(f.game));
    }

    @Test @DisplayName("UT-BT-10: with a 6 the bot brings a new piece out of the castle instead of a plain step")
    void sixBringsAPieceOut() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        Piece onBoard = f.piece(0, 0);
        int star = f.find(onBoard, Board.SquareType.PROTECTION, 8);
        assertTrue(star > 7, "the board has a protection square on red's route");
        f.put(0, 0, star - 6);                               // the plain 6 would even land on a protected square
        f.roll(6);
        assertTrue(f.game.isSafeSquare(onBoard.ringAt(star), onBoard.indexAt(star)));
        assertEquals(1, new Bot(new Random(1)).choosePiece(f.game));   // piece 1 is the first piece in the castle
    }

    @Test @DisplayName("UT-BT-11: the bot enters the home path, where no opponent can capture it")
    void prefersTheHomePath() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        Piece runner = f.piece(0, 0);
        f.put(0, 0, runner.getCommonLength() - 2);           // 3 steps take it onto the home path
        Piece other = f.piece(0, 1);
        int star = f.find(other, Board.SquareType.PROTECTION, 8);
        assertTrue(star > 7, "the board has a protection square on red's route");
        f.put(0, 1, star - 3);                               // the other piece would land on a protected square
        f.roll(3);
        assertEquals(0, new Bot(new Random(1)).choosePiece(f.game));
    }

    // ------------------------------------------------------------------ chooseSurpriseTarget

    @Test @DisplayName("UT-BT-12: 'move an opponent back' surprise: the bot picks the opponent piece farthest along")
    void surpriseTargetIsTheFarthestOpponent() {
        Fixture f = new Fixture(Difficulty.MEDIUM, PlayerColor.RED, PlayerColor.GREEN);
        Piece red = f.piece(0, 0), green0 = f.piece(1, 0), green1 = f.piece(1, 1);
        int surprise = f.find(red, Board.SquareType.SURPRISE, 3);
        assertTrue(surprise > 2, "the board has a surprise square on red's route");
        f.put(0, 0, surprise - 2);
        f.put(1, 0, f.regularRun(green0, 10, 4) + 4);
        f.put(1, 1, f.regularRun(green1, green0.getProgress() + 8, 4) + 4);
        assertTrue(green1.getProgress() > green0.getProgress());
        f.dice.push(1, 1, 15);                               // step 2, boost 2, event 15 = move an opponent back
        f.game.roll();
        f.game.move(0);
        assertTrue(f.game.isAwaitingSurpriseTarget());
        assertArrayEquals(new int[]{1, 1}, new Bot(new Random(1)).chooseSurpriseTarget(f.game));
    }

    @Test @DisplayName("UT-BT-13: when no surprise target is being chosen, the bot returns null")
    void noSurpriseTargetReturnsNull() {
        Fixture f = new Fixture(Difficulty.MEDIUM, PlayerColor.RED, PlayerColor.GREEN);
        assertNull(new Bot(new Random(1)).chooseSurpriseTarget(f.game));
    }

    // ------------------------------------------------------------------ explainPiece

    @Test @DisplayName("UT-BT-14: the bot explains its choice: finishing move, and a piece that cannot move")
    void explainsTheMove() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        f.put(0, 0, 10);
        f.put(0, 2, f.piece(0, 2).getFinishProgress() - 4);
        f.roll(4);
        Bot bot = new Bot(new Random(1));
        assertEquals("This move reaches Finish Home!", bot.explainPiece(f.game, 2));
        assertEquals("No legal move is available.", bot.explainPiece(f.game, 1));   // piece 1 is in the castle, roll 4
    }
}