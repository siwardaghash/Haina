
package model;

import java.util.List;

/**
 * Implements the rules of Classic Mode,
 * where each player competes individually.
 */
public final class ClassicModeStrategy implements GameModeStrategy {

    @Override
    public boolean areTeammates(PlayerColor first, PlayerColor second) {
        return false;
    }

    @Override
    public boolean isGameOver(
            List<Game.Player> players,
            List<Game.Player> finishingOrder) {

        return finishingOrder.size() == players.size() - 1;
    }

    @Override
    public int getWinningTeam(List<Game.Player> players) {
        return -1;
    }

    @Override
    public String getGameOverMessage(int winningTeam) {
        return "Game finished! View the final rankings.";
    }
}
