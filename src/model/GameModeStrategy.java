
package model;

import java.util.List;

/**
 * Strategy interface for the different game modes.
 * Separates Classic and Team Mode rules from Game.
 */
public interface GameModeStrategy {

    boolean areTeammates(PlayerColor first, PlayerColor second);

    boolean isGameOver(
            List<Game.Player> players,
            List<Game.Player> finishingOrder);

    int getWinningTeam(List<Game.Player> players);

    String getGameOverMessage(int winningTeam);
}
