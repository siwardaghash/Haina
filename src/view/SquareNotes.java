package view;

import model.Board;
import model.Game;
import model.Piece;
import model.PlayerColor;

/**
 * Bonus (lecturer feedback): the hover note for each special square of the board.
 * Only the texts live here; BoardCanvas finds which square is under the mouse.
 */
final class SquareNotes {
    private SquareNotes() { }

    /** The note for one square of track {@code ring}, or null when the square needs none. */
    static String describe(Board.Square square, int ring, Game game) {
        String text;
        switch (square.getType()) {
            case START: text = tip("# Start square of " + nameOf(square.getOwner(), game),
                    "Pieces come out of the castle here on a 6.<br>Safe square: nobody is captured here."); break;
            case ARROW: text = tip("\u2192 Arrow of " + nameOf(square.getOwner(), game),
                    (ring == 0 ? "A " + square.getOwner().getLabel() + " piece turns here into its home path."
                               : "A " + square.getOwner().getLabel() + " piece moves here to the next inner track.")
                    + "<br>For the other colours it is a regular square."); break;
            case PROTECTION: text = tip("\u2605 Safe square", "Nobody can be captured here, and pieces of different colours can share it."); break;
            case QUESTION_EASY: text = tip("? Question: easy", "Answer right: 1 step forward. Wrong: 1 step back."); break;
            case QUESTION_MEDIUM: text = tip("? Question: medium", "Answer right: 2 steps forward. Wrong: 2 steps back."); break;
            case QUESTION_HARD: text = tip("? Question: hard", "Answer right: 3 steps forward. Wrong: 3 steps back."); break;
            case SURPRISE: text = tip("! Surprise square", "One random event: straight to FINISH, back to the castle, back 3 squares,<br>lose your next turn, an extra roll, or send an opponent back. Safe square."); break;
            default: text = null;
        }
        for (Game.Player player : game.getPlayers()) {                 // a Double Block on this square
            int n = 0;
            for (Piece pc : player.getPieces())
                if (pc.isOnCommonPath() && pc.getRing() == square.getRing() && pc.getBoardIndex() == square.getIndex()) n++;
            if (n >= 2) {
                String block = "<b>Double Block of " + player.getName() + "</b>: opponents cannot pass or land here.";
                text = text == null ? "<html>" + block + "</html>" : text.replace("</html>", "<br>" + block + "</html>");
            }
        }
        return text;
    }

    private static String nameOf(PlayerColor color, Game game) {
        for (Game.Player p : game.getPlayers()) if (p.getColor() == color) return p.getName() + " (" + color.getLabel() + ")";
        return color.getLabel();
    }

    private static String tip(String title, String text) {
        return "<html><b>" + title + "</b><br>" + text + "</html>";
    }
}
