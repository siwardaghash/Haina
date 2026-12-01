
package model;

import java.util.List;

/**
 * Implements the rules of Team Mode (2VS2),
 * where players compete in two opposing teams.
 */
public final class TeamModeStrategy implements GameModeStrategy {

    @Override
    public boolean areTeammates(PlayerColor first, PlayerColor second) {
        return GameConfig.teamOf(first) == GameConfig.teamOf(second);
    }

    @Override
    public boolean isGameOver(
            List<Game.Player> players,
            List<Game.Player> finishingOrder) {

        return getWinningTeam(players) != -1;
    }

    @Override
    public int getWinningTeam(List<Game.Player> players) {

        for (int team = 0; team < 2; team++) {

            boolean complete = true;

            for (Game.Player player : players) {

                if (GameConfig.teamOf(player.getColor()) != team) {
                    continue;
                }

                for (Piece piece : player.getPieces()) {
                    if (!piece.isFinished()) {
                        complete = false;
                        break;
                    }
                }
            }

            if (complete) {
                return team;
            }
        }

        return -1;
    }

    @Override
    public String getGameOverMessage(int winningTeam) {

        if (winningTeam == -1) {
            return "";
        }

        return "Team "
                + (winningTeam == 0
                        ? "RED + YELLOW"
                        : "GREEN + BLUE")
                + " wins!";
    }
}
