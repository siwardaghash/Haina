
package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Verifies that actual gameplay records question answers
 * in the correct player's performance tracker.
 */
class GameQuestionPerformanceTest {

    private Fixture gameWithPendingQuestion() {
        Fixture f = new Fixture(
                Difficulty.MEDIUM,
                PlayerColor.RED,
                PlayerColor.GREEN);

        f.game.setQuestionBank(Fixture.questionBank());

        Piece piece = f.piece(0, 0);

        Board.SquareType questionType = null;
        int questionPosition = -1;

        for (Board.SquareType type : new Board.SquareType[]{
                Board.SquareType.QUESTION_EASY,
                Board.SquareType.QUESTION_MEDIUM,
                Board.SquareType.QUESTION_HARD}) {

            int position = f.find(piece, type, 3);

            if (position > 2) {
                questionType = type;
                questionPosition = position;
                break;
            }
        }

        assertNotNull(questionType);

        f.put(0, 0, questionPosition - 2);
        f.roll(2, 2);
        f.game.move(0);

        assertNotNull(f.game.getPendingQuestion());

        return f;
    }

    @Test
    void correctGameplayAnswerIsRecorded() {
        Fixture f = gameWithPendingQuestion();

        String playerName = f.game.getCurrentPlayer().getName();
        Question question = f.game.getPendingQuestion();

        assertTrue(f.game.answerQuestion(question.getCorrect()));

        QuestionPerformance stats =
                f.game.getQuestionPerformanceTracker()
                        .getPerformance(playerName);

        assertEquals(1, stats.correctAnswers());
        assertEquals(0, stats.incorrectAnswers());
    }

    @Test
    void incorrectGameplayAnswerIsRecorded() {
        Fixture f = gameWithPendingQuestion();

        String playerName = f.game.getCurrentPlayer().getName();
        Question question = f.game.getPendingQuestion();

        int wrongAnswer = (question.getCorrect() + 1) % 4;

        assertFalse(f.game.answerQuestion(wrongAnswer));

        QuestionPerformance stats =
                f.game.getQuestionPerformanceTracker()
                        .getPerformance(playerName);

        assertEquals(0, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());
    }
}
