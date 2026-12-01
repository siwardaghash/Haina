
package model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameModeStrategyTest {

    private final GameModeStrategy classic =
            new ClassicModeStrategy();

    private final GameModeStrategy team =
            new TeamModeStrategy();

    private Fixture createGame() {
        return new Fixture(
                Difficulty.EASY,
                GameConfig.GameMode.TEAMS_2V2,
                PlayerColor.RED,
                PlayerColor.YELLOW,
                PlayerColor.GREEN,
                PlayerColor.BLUE);
    }

    private void finishPlayer(Fixture f, PlayerColor color) {
        for (Game.Player player : f.game.getPlayers()) {
            if (player.getColor() == color) {
                for (Piece piece : player.getPieces()) {
                    piece.setProgress(piece.getFinishProgress());
                }
            }
        }
    }

    @Test
    @DisplayName("Classic Mode: players have no teammates")
    void classicHasNoTeammates() {
        assertFalse(classic.areTeammates(
                PlayerColor.RED, PlayerColor.YELLOW));

        assertFalse(classic.areTeammates(
                PlayerColor.GREEN, PlayerColor.BLUE));
    }

    @Test
    @DisplayName("Team Mode: opposite players are teammates")
    void correctTeamAssignments() {
        assertTrue(team.areTeammates(
                PlayerColor.RED, PlayerColor.YELLOW));

        assertTrue(team.areTeammates(
                PlayerColor.GREEN, PlayerColor.BLUE));
    }

    @Test
    @DisplayName("Team Mode: opposing teams are not teammates")
    void opposingTeams() {
        assertFalse(team.areTeammates(
                PlayerColor.RED, PlayerColor.GREEN));

        assertFalse(team.areTeammates(
                PlayerColor.YELLOW, PlayerColor.BLUE));
    }

    @Test
    @DisplayName("Classic Mode: game ends after three finishers")
    void classicVictoryCondition() {
        Fixture f = createGame();

        List<Game.Player> players = f.game.getPlayers();
        List<Game.Player> finishingOrder = new ArrayList<>();

        finishingOrder.add(players.get(0));
        finishingOrder.add(players.get(1));

        assertFalse(classic.isGameOver(
                players, finishingOrder));

        finishingOrder.add(players.get(2));

        assertTrue(classic.isGameOver(
                players, finishingOrder));

        assertEquals(-1, classic.getWinningTeam(players));
    }

    @Test
    @DisplayName("Team Mode: one finished player cannot win alone")
    void oneTeammateCannotWin() {
        Fixture f = createGame();

        finishPlayer(f, PlayerColor.RED);

        assertEquals(-1,
                team.getWinningTeam(f.game.getPlayers()));

        assertFalse(team.isGameOver(
                f.game.getPlayers(), new ArrayList<>()));
    }

    @Test
    @DisplayName("Team Mode: Team A wins")
    void teamAWins() {
        Fixture f = createGame();

        finishPlayer(f, PlayerColor.RED);
        finishPlayer(f, PlayerColor.YELLOW);

        assertEquals(0,
                team.getWinningTeam(f.game.getPlayers()));

        assertTrue(team.isGameOver(
                f.game.getPlayers(), new ArrayList<>()));
    }

    @Test
    @DisplayName("Team Mode: Team B wins")
    void teamBWins() {
        Fixture f = createGame();

        finishPlayer(f, PlayerColor.GREEN);
        finishPlayer(f, PlayerColor.BLUE);

        assertEquals(1,
                team.getWinningTeam(f.game.getPlayers()));

        assertTrue(team.isGameOver(
                f.game.getPlayers(), new ArrayList<>()));
    }

    @Test
    @DisplayName("Classic Mode: correct victory message")
    void classicVictoryMessage() {
        assertEquals(
                "Game finished! View the final rankings.",
                classic.getGameOverMessage(-1));
    }

    @Test
    @DisplayName("Team Mode: correct victory messages")
    void teamVictoryMessages() {
        assertEquals(
                "Team RED + YELLOW wins!",
                team.getGameOverMessage(0));

        assertEquals(
                "Team GREEN + BLUE wins!",
                team.getGameOverMessage(1));
    }
}
