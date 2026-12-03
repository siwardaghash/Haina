package model;

import java.util.Random;

public final class MoveAdvisor {

    private final Bot strategy = new Bot(new Random());

    public int suggestPiece(Game game) {

        if (game == null
                || game.isGameOver()
                || !game.isAwaitingPiece()
                || game.getCurrentPlayer().isBot()
                || game.getPendingQuestion() != null
                || game.isAwaitingSurpriseTarget()) {

            return -1;
        }

        return strategy.choosePiece(game);
    }
}
