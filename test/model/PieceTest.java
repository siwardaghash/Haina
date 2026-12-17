package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for Piece: progress, castle, common path, home path and finish. Lady Shannan. */
class PieceTest {

    @Test @DisplayName("A new piece starts in its castle")
    void newPieceStartsInCastle() {
        Piece p = new Piece(PlayerColor.RED, 1);
        assertEquals(-1, p.getProgress());
        assertTrue(p.isInCastle());
        assertFalse(p.isOnCommonPath());
    }

    @Test @DisplayName("Progress 0 is the first square of the common path")
    void progressZeroIsOnCommonPath() {
        Piece p = new Piece(PlayerColor.RED, 1);
        p.setProgress(0);
        assertTrue(p.isOnCommonPath());
        assertFalse(p.isInCastle());
    }

    @Test @DisplayName("The common path on Easy has 51 squares")
    void easyCommonPathLength() {
        assertEquals(51, new Piece(PlayerColor.RED, 1, Difficulty.EASY).getCommonLength());
    }

    @Test @DisplayName("The finish is 5 steps after the end of the common path")
    void finishIsFiveStepsAfterCommonPath() {
        Piece p = new Piece(PlayerColor.RED, 1);
        assertEquals(p.getCommonLength() + 5, p.getFinishProgress());
    }

    @Test @DisplayName("The first progress value after the common path starts the home path")
    void homePathStartsAfterCommonPath() {
        Piece p = new Piece(PlayerColor.RED, 1);
        p.setProgress(p.getCommonLength());
        assertTrue(p.isOnHomePath());
        assertFalse(p.isOnCommonPath());
        assertEquals(0, p.getHomePathIndex());
    }

    @Test @DisplayName("A piece on the common path has no home path index")
    void homePathIndexIsMinusOneOnCommonPath() {
        Piece p = new Piece(PlayerColor.RED, 1);
        p.setProgress(3);
        assertEquals(-1, p.getHomePathIndex());
    }

    @Test @DisplayName("A piece at the finish progress is finished and not on the home path")
    void finishedAtFinishProgress() {
        Piece p = new Piece(PlayerColor.RED, 1);
        p.setProgress(p.getFinishProgress());
        assertTrue(p.isFinished());
        assertFalse(p.isOnHomePath());
    }

    @Test @DisplayName("Progress below -1 is rejected")
    void progressBelowCastleIsRejected() {
        Piece p = new Piece(PlayerColor.RED, 1);
        assertThrows(IllegalArgumentException.class, () -> p.setProgress(-2));
    }

    @Test @DisplayName("Progress beyond the finish is rejected")
    void progressBeyondFinishIsRejected() {
        Piece p = new Piece(PlayerColor.RED, 1);
        int beyond = p.getFinishProgress() + 1;
        assertThrows(IllegalArgumentException.class, () -> p.setProgress(beyond));
    }

    @Test @DisplayName("Positions outside the common path have no ring or board square")
    void outOfRangePositionsHaveNoSquare() {
        Piece p = new Piece(PlayerColor.RED, 1);
        assertEquals(-1, p.ringAt(-1));
        assertEquals(-1, p.indexAt(p.getCommonLength()));
    }

    @Test @DisplayName("Red and green start on different squares")
    void coloursStartOnDifferentSquares() {
        int red = new Piece(PlayerColor.RED, 1).indexAt(0);
        int green = new Piece(PlayerColor.GREEN, 1).indexAt(0);
        assertNotEquals(red, green);
    }

    @Test @DisplayName("On Medium a new piece starts on the middle ring")
    void mediumPieceStartsOnMiddleRing() {
        Piece p = new Piece(PlayerColor.RED, 1, Difficulty.MEDIUM);
        assertEquals(1, p.ringAt(0));
    }
}
