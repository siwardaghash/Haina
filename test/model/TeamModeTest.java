package model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for 2v2 Team Mode (TeamModeStrategy, GameConfig teams, team rules in Game).
 * Developer: Siwar Daghash. Test IDs UT-TM-01 .. UT-TM-12, in the order of the tests below.
 */
class TeamModeTest {

    private static void check(boolean condition, String explanation) {
        assertTrue(condition, explanation);
    }

    private static List<GameConfig.PlayerSetup> players() {
        return Arrays.asList(
                new GameConfig.PlayerSetup("Red", PlayerColor.RED),
                new GameConfig.PlayerSetup("Green", PlayerColor.GREEN),
                new GameConfig.PlayerSetup("Yellow", PlayerColor.YELLOW),
                new GameConfig.PlayerSetup("Blue", PlayerColor.BLUE));
    }

    private static Game create(boolean teams) {
        GameConfig config = teams
                ? new GameConfig(Difficulty.EASY, players(), GameConfig.GameMode.TEAMS_2V2)
                : new GameConfig(Difficulty.EASY, players());
        return new Game(config, new Board(Difficulty.EASY), new Random(42));
    }

    private static Game.Player player(Game game, PlayerColor color) {
        for (Game.Player player : game.getPlayers()) {
            if (player.getColor() == color) return player;
        }
        throw new AssertionError("Missing player " + color);
    }

    private static Object invoke(Game game, String method, Class<?>[] parameters, Object... arguments)
            throws Exception {
        Method m = Game.class.getDeclaredMethod(method, parameters);
        m.setAccessible(true);
        return m.invoke(game, arguments);
    }

    private static void finishPlayer(Game game, PlayerColor color) {
        for (Piece piece : player(game, color).getPieces()) {
            piece.setProgress(piece.getFinishProgress());
        }
    }

    private static void update(Game game) throws Exception {
        invoke(game, "updateFinishingOrder", new Class<?>[0]);
    }

    @Test @DisplayName("UT-TM-01 Team Mode: teams are Red + Yellow and Green + Blue; four players are required")
    void configuration() {
        check(!new GameConfig(Difficulty.EASY, players()).isTeamMode(), "Classic is default");
        check(GameConfig.teamOf(PlayerColor.RED) == GameConfig.teamOf(PlayerColor.YELLOW), "Red + Yellow team");
        check(GameConfig.teamOf(PlayerColor.GREEN) == GameConfig.teamOf(PlayerColor.BLUE), "Green + Blue team");
        check(GameConfig.teamOf(PlayerColor.RED) != GameConfig.teamOf(PlayerColor.GREEN), "Distinct teams");
        try {
            new GameConfig(Difficulty.EASY, players().subList(0, 2), GameConfig.GameMode.TEAMS_2V2);
            throw new AssertionError("Teams accepted fewer than four players");
        } catch (IllegalArgumentException expected) {
            check(true, "Reject incomplete team mode");
        }
    }

    @Test @DisplayName("UT-TM-02 Team Mode: the game ends when both players of one team have finished")
    void teamVictories() throws Exception {
        Game a = create(true);
        finishPlayer(a, PlayerColor.RED);
        update(a);
        check(!a.isGameOver(), "One teammate finishing must not end the game");
        finishPlayer(a, PlayerColor.YELLOW);
        update(a);
        check(a.isGameOver() && a.getWinningTeam() == 0, "Red + Yellow win as a team");
        check(a.getFinishedAtMillis() > 0, "Team A finish time recorded");

        Game b = create(true);
        finishPlayer(b, PlayerColor.GREEN);
        finishPlayer(b, PlayerColor.BLUE);
        update(b);
        check(b.isGameOver() && b.getWinningTeam() == 1, "Green + Blue win as a team");
    }

    @Test @DisplayName("UT-TM-03 Classic: the game ends when three of four finish; no winning team")
    void classicStillWorks() throws Exception {
        Game classic = create(false);
        finishPlayer(classic, PlayerColor.RED);
        finishPlayer(classic, PlayerColor.GREEN);
        update(classic);
        check(!classic.isGameOver(), "Two of four finishers don't end Classic");
        finishPlayer(classic, PlayerColor.BLUE);
        update(classic);
        check(classic.isGameOver(), "Classic ends when three of four finish");
        check(classic.getFinishingOrder().size() == 4, "Classic ranks all four players");
        check(classic.getWinningTeam() == -1, "Classic has no winning team");
    }

    /** Find an unprotected shared square using each piece's actual track coordinates. */
    private static int[] sharedSquare(Game game, Piece first, Piece second) {
        for (int a = 0; a < first.getCommonLength(); a++) {
            for (int b = 0; b < second.getCommonLength(); b++) {
                if (first.ringAt(a) == second.ringAt(b)
                        && first.indexAt(a) == second.indexAt(b)
                        && !game.isSafeSquare(first.ringAt(a), first.indexAt(a))) {
                    return new int[]{a, b};
                }
            }
        }
        throw new AssertionError("No shared unprotected square found");
    }

    @Test @DisplayName("UT-TM-04 Team Mode: a teammate is never captured; Classic still captures")
    void friendlyCapture() throws Exception {
        Game teams = create(true);
        Piece red = player(teams, PlayerColor.RED).getPieces().get(0);
        Piece yellow = player(teams, PlayerColor.YELLOW).getPieces().get(0);
        int[] positions = sharedSquare(teams, red, yellow);
        red.setProgress(positions[0]);
        yellow.setProgress(positions[1]);
        int caught = (Integer) invoke(teams, "captureOnLanding", new Class<?>[]{Piece.class}, red);
        check(caught == 0 && yellow.getProgress() == positions[1], "Teammate is never captured");

        Game classic = create(false);
        Piece classicRed = player(classic, PlayerColor.RED).getPieces().get(0);
        Piece classicBlue = player(classic, PlayerColor.BLUE).getPieces().get(0);
        int[] classicPositions = sharedSquare(classic, classicRed, classicBlue);
        classicRed.setProgress(classicPositions[0]);
        classicBlue.setProgress(classicPositions[1]);
        int captures = (Integer) invoke(classic, "captureOnLanding", new Class<?>[]{Piece.class}, classicRed);
        check(captures == 1 && classicBlue.isInCastle(), "Classic still captures other colors");
    }

    @Test @DisplayName("UT-TM-05 Team Mode: a teammate's Double Block does not block, an opponent's does")
    void friendlyBlock() throws Exception {
        Game teams = create(true);
        Piece yellow1 = player(teams, PlayerColor.YELLOW).getPieces().get(0);
        Piece yellow2 = player(teams, PlayerColor.YELLOW).getPieces().get(1);
        Piece red = player(teams, PlayerColor.RED).getPieces().get(0);
        int[] loc = sharedSquare(teams, red, yellow1);
        yellow1.setProgress(loc[1]);
        yellow2.setProgress(loc[1]);
        int ring = yellow1.getRing(), index = yellow1.getBoardIndex();
        Class<?>[] sig = {PlayerColor.class, int.class, int.class};
        check(!(Boolean) invoke(teams, "hasOpposingBlock", sig, PlayerColor.RED, ring, index),
                "Yellow double block must not block Red teammate");
        check((Boolean) invoke(teams, "hasOpposingBlock", sig, PlayerColor.GREEN, ring, index),
                "Yellow double block must block Green opponent");
    }

    @Test @DisplayName("UT-TM-06 Team Mode: no team has won at the start of the game")
    void noWinnerAtStart() {
        Game game = create(true);
        assertEquals(-1, game.getWinningTeam());
        assertFalse(game.isGameOver());
    }

    @Test @DisplayName("UT-TM-07 Team Mode: one unfinished piece stops the team from winning")
    void oneUnfinishedPieceBlocksTeamWin() {
        Game game = create(true);
        finishPlayer(game, PlayerColor.RED);
        finishPlayer(game, PlayerColor.YELLOW);
        player(game, PlayerColor.YELLOW).getPieces().get(3).setProgress(10);
        assertEquals(-1, new TeamModeStrategy().getWinningTeam(game.getPlayers()));
    }

    @Test @DisplayName("UT-TM-08 Team Mode: one finished player from each team is not a win")
    void oneFromEachTeamIsNotAWin() throws Exception {
        Game game = create(true);
        finishPlayer(game, PlayerColor.RED);
        finishPlayer(game, PlayerColor.GREEN);
        update(game);
        assertFalse(game.isGameOver());
        assertEquals(-1, game.getWinningTeam());
    }

    @Test @DisplayName("UT-TM-09 Team Mode: a piece of the opposing team is still captured")
    void opponentIsCapturedInTeamMode() throws Exception {
        Game game = create(true);
        Piece red = player(game, PlayerColor.RED).getPieces().get(0);
        Piece green = player(game, PlayerColor.GREEN).getPieces().get(0);
        int[] positions = sharedSquare(game, red, green);
        red.setProgress(positions[0]);
        green.setProgress(positions[1]);
        int captured = (Integer) invoke(game, "captureOnLanding", new Class<?>[]{Piece.class}, red);
        assertEquals(1, captured);
        assertTrue(green.isInCastle());
    }

    @Test @DisplayName("UT-TM-10 Team Mode: a missing colour has no team")
    void missingColourIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> GameConfig.teamOf(null));
    }

    @Test @DisplayName("UT-TM-11 Team Mode: there is no victory message while no team has won")
    void noMessageWithoutWinner() {
        assertEquals("", new TeamModeStrategy().getGameOverMessage(-1));
    }

    @Test @DisplayName("UT-TM-12 Team Mode: a game with three players is rejected")
    void threePlayersAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameConfig(Difficulty.EASY, players().subList(0, 3), GameConfig.GameMode.TEAMS_2V2));
    }
}
