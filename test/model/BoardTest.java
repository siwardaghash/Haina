package model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BoardTest {

    private Board createBoard(Difficulty difficulty) {
        return new Board(difficulty, new Random(7));
    }

    @Test
    @DisplayName("UT-BD-01: Easy board has one ring with 52 squares")
    void easyBoardLayout() {
        Board board = createBoard(Difficulty.EASY);

        assertEquals(Difficulty.EASY, board.getDifficulty());
        assertEquals(1, board.getRings().size());
        assertEquals(52, board.getRings().get(0).size());
    }

    @Test
    @DisplayName("UT-BD-02: Medium board has two rings")
    void mediumBoardLayout() {
        Board board = createBoard(Difficulty.MEDIUM);

        assertEquals(2, board.getRings().size());
        assertEquals(52, board.getRings().get(0).size());
        assertEquals(64, board.getRings().get(1).size());
    }

    @Test
    @DisplayName("UT-BD-03: Hard board has three rings")
    void hardBoardLayout() {
        Board board = createBoard(Difficulty.HARD);

        assertEquals(3, board.getRings().size());
        assertEquals(52, board.getRings().get(0).size());
        assertEquals(64, board.getRings().get(1).size());
        assertEquals(72, board.getRings().get(2).size());
    }

    @Test
    @DisplayName("UT-BD-04: Protection square counts match difficulty")
    void protectionSquareCounts() {
        assertEquals(4L, createBoard(Difficulty.EASY)
                .count(Board.SquareType.PROTECTION));

        assertEquals(8L, createBoard(Difficulty.MEDIUM)
                .count(Board.SquareType.PROTECTION));

        assertEquals(12L, createBoard(Difficulty.HARD)
                .count(Board.SquareType.PROTECTION));
    }

    @Test
    @DisplayName("UT-BD-05: Easy board has no question squares")
    void easyHasNoQuestions() {
        Board board = createBoard(Difficulty.EASY);

        assertEquals(0L, board.count(Board.SquareType.QUESTION_EASY));
        assertEquals(0L, board.count(Board.SquareType.QUESTION_MEDIUM));
        assertEquals(0L, board.count(Board.SquareType.QUESTION_HARD));
    }

    @Test
    @DisplayName("UT-BD-06: Medium board has two questions of each level")
    void mediumQuestionDistribution() {
        Board board = createBoard(Difficulty.MEDIUM);

        assertEquals(2L, board.count(Board.SquareType.QUESTION_EASY));
        assertEquals(2L, board.count(Board.SquareType.QUESTION_MEDIUM));
        assertEquals(2L, board.count(Board.SquareType.QUESTION_HARD));
    }

    @Test
    @DisplayName("UT-BD-07: Hard board has three questions of each level")
    void hardQuestionDistribution() {
        Board board = createBoard(Difficulty.HARD);

        assertEquals(3L, board.count(Board.SquareType.QUESTION_EASY));
        assertEquals(3L, board.count(Board.SquareType.QUESTION_MEDIUM));
        assertEquals(3L, board.count(Board.SquareType.QUESTION_HARD));
    }

    @Test
    @DisplayName("UT-BD-08: Surprise square counts match difficulty")
    void surpriseSquareCounts() {
        assertEquals(0L, createBoard(Difficulty.EASY)
                .count(Board.SquareType.SURPRISE));

        assertEquals(2L, createBoard(Difficulty.MEDIUM)
                .count(Board.SquareType.SURPRISE));

        assertEquals(3L, createBoard(Difficulty.HARD)
                .count(Board.SquareType.SURPRISE));
    }

    @Test
    @DisplayName("UT-BD-09: Four start squares have correct positions and owners")
    void startSquarePositions() {
        PlayerColor[] colors = {
                PlayerColor.RED,
                PlayerColor.GREEN,
                PlayerColor.YELLOW,
                PlayerColor.BLUE
        };

        for (Difficulty difficulty : Difficulty.values()) {
            Board board = createBoard(difficulty);

            assertEquals(4L, board.count(Board.SquareType.START));

            List<Board.Square> outerRing =
                    board.getRings().get(board.getRings().size() - 1);

            for (int i = 0; i < colors.length; i++) {
                int position = i * outerRing.size() / 4;

                assertEquals(Board.SquareType.START,
                        outerRing.get(position).getType());

                assertEquals(colors[i],
                        outerRing.get(position).getOwner());
            }
        }
    }

    @Test
    @DisplayName("UT-BD-10: Arrow squares have correct positions and owners")
    void arrowSquarePositions() {
        PlayerColor[] colors = {
                PlayerColor.RED,
                PlayerColor.GREEN,
                PlayerColor.YELLOW,
                PlayerColor.BLUE
        };

        for (Difficulty difficulty : Difficulty.values()) {
            Board board = createBoard(difficulty);

            assertEquals(4L * board.getRings().size(),
                    board.count(Board.SquareType.ARROW));

            for (int r = 0; r < board.getRings().size(); r++) {
                List<Board.Square> ring = board.getRings().get(r);
                int distance = r == 0 ? 2 : 7;

                for (int i = 0; i < colors.length; i++) {
                    int start = i * ring.size() / 4;
                    int position =
                            (start + ring.size() - distance) % ring.size();

                    assertEquals(Board.SquareType.ARROW,
                            ring.get(position).getType());

                    assertEquals(colors[i],
                            ring.get(position).getOwner());
                }
            }
        }
    }

    @Test
    @DisplayName("UT-BD-11: Same random seed produces identical square placement")
    void reproducibleBoardPlacement() {
        Board first = new Board(Difficulty.HARD, new Random(7));
        Board second = new Board(Difficulty.HARD, new Random(7));

        for (int r = 0; r < first.getRings().size(); r++) {
            for (int i = 0; i < first.getRings().get(r).size(); i++) {
                assertEquals(
                        first.getRings().get(r).get(i).getType(),
                        second.getRings().get(r).get(i).getType());
            }
        }
    }

    @Test
    @DisplayName("UT-BD-12: Null board constructor arguments are rejected")
    void invalidConstructorArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> new Board(null, new Random(7)));

        assertThrows(IllegalArgumentException.class,
                () -> new Board(Difficulty.EASY, null));
    }
}