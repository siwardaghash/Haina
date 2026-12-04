package model;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Regression tests for the optional Smart Move Assistant. */
class MoveAdvisorTest {
    private final MoveAdvisor advisor = new MoveAdvisor();
    private final Bot strategy = new Bot(new Random(1));

    @Test void noSuggestionBeforeRoll() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        assertEquals(-1, advisor.suggestPiece(f.game));
    }

    @Test void recommendsLegalMoveInEveryDifficulty() {
        for (Difficulty d : Difficulty.values()) {
            Fixture f = new Fixture(d, PlayerColor.RED, PlayerColor.GREEN);
            if (d == Difficulty.EASY) f.roll(6); else f.roll(6, 2);
            int index = advisor.suggestPiece(f.game);
            assertTrue(index >= 0 && f.game.canMove(index), d.toString());
        }
    }

    @Test void suggestionDoesNotChangeGameState() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        f.roll(6);
        Game.Player player = f.game.getCurrentPlayer();
        int logSize = f.game.getLog().size();
        String message = f.game.getMessage();
        int[] before = f.game.getPlayers().stream().flatMap(p -> p.getPieces().stream())
                .mapToInt(Piece::getProgress).toArray();
        int index = advisor.suggestPiece(f.game);
        strategy.explainPiece(f.game, index);
        assertArrayEquals(before, f.game.getPlayers().stream().flatMap(p -> p.getPieces().stream())
                .mapToInt(Piece::getProgress).toArray());
        assertSame(player, f.game.getCurrentPlayer());
        assertEquals(logSize, f.game.getLog().size());
        assertEquals(message, f.game.getMessage());
        assertEquals(6, f.game.getStepDie());
        assertTrue(f.game.isAwaitingPiece());
    }

    @Test void noSuggestionForBot() {
        GameConfig config = new GameConfig(Difficulty.EASY, Arrays.asList(
                new GameConfig.PlayerSetup("Bot", PlayerColor.RED, true),
                new GameConfig.PlayerSetup("Human", PlayerColor.GREEN)));
        ScriptedRandom dice = new ScriptedRandom();
        Game game = new Game(config, new Board(Difficulty.EASY), dice);
        dice.push(5); game.roll();
        assertTrue(game.getCurrentPlayer().isBot());
        assertTrue(game.isAwaitingPiece());
        assertEquals(-1, advisor.suggestPiece(game));
    }

    @Test void recommendsFinishingAndExplainsIt() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        f.put(0, 0, 10);
        f.put(0, 2, f.piece(0, 2).getFinishProgress() - 4);
        f.roll(4);
        assertEquals(2, advisor.suggestPiece(f.game));
        assertTrue(strategy.explainPiece(f.game, 2).contains("Finish Home"));
    }

    @Test void explainsCastleExit() {
        Fixture f = new Fixture(Difficulty.EASY, PlayerColor.RED, PlayerColor.GREEN);
        f.roll(6);
        assertTrue(strategy.explainPiece(f.game, advisor.suggestPiece(f.game)).contains("castle"));
    }

    @Test void noSuggestionWhileQuestionPending() {
        Fixture f = new Fixture(Difficulty.MEDIUM, PlayerColor.RED, PlayerColor.GREEN);
        f.game.setQuestionBank(Fixture.questionBank());
        int target = -1;
        for (Board.SquareType type : new Board.SquareType[]{Board.SquareType.QUESTION_EASY,
                Board.SquareType.QUESTION_MEDIUM, Board.SquareType.QUESTION_HARD}) {
            target = f.find(f.piece(0, 0), type, 3);
            if (target > 2) break;
        }
        assertTrue(target > 2);
        f.put(0, 0, target - 2); f.roll(2, 2); f.game.move(0);
        assertNotNull(f.game.getPendingQuestion());
        assertEquals(-1, advisor.suggestPiece(f.game));
    }

    @Test void teammateIsNotDescribedAsCapture() {
        Fixture f = new Fixture(Difficulty.EASY, GameConfig.GameMode.TEAMS_2V2,
                PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE);
        Piece red = f.piece(0, 0), teammate = f.piece(2, 0);
        int p = -1, q = -1;
        for (int i = 1; i + 3 < red.getCommonLength(); i++) {
            if (f.typeAt(red, i + 3) != Board.SquareType.REGULAR) continue;
            int candidate = f.sameSquare(teammate, red, i + 3);
            if (candidate > 0) { p = i; q = candidate; break; }
        }
        assertTrue(p >= 0 && q > 0);
        f.put(0, 0, p); f.put(2, 0, q); f.roll(3);
        int index = advisor.suggestPiece(f.game);
        assertEquals(0, index);
        assertFalse(strategy.explainPiece(f.game, index).contains("Capture an opponent"));
        f.game.move(index);
        assertEquals(q, teammate.getProgress());
    }

    @Test void invalidGameReturnsNoSuggestion() {
        assertEquals(-1, advisor.suggestPiece(null));
    }
}
