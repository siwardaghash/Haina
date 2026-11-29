
package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class QuestionPerformanceTest {

    @Test
    void newPlayerStartsWithZeroAnswers() {
        QuestionPerformance stats =
                new QuestionPerformance(0, 0);

        assertEquals(0, stats.totalAnswers());
        assertEquals(0.0, stats.accuracyPercentage());
    }

    @Test
    void correctAnswerUpdatesStatistics() {
        QuestionPerformance stats =
                new QuestionPerformance(0, 0);

        QuestionPerformance updated =
                stats.withAnswer(true);

        assertEquals(1, updated.correctAnswers());
        assertEquals(0, updated.incorrectAnswers());
        assertEquals(100.0, updated.accuracyPercentage());
    }

    @Test
    void incorrectAnswerUpdatesStatistics() {
        QuestionPerformance stats =
                new QuestionPerformance(2, 0);

        QuestionPerformance updated =
                stats.withAnswer(false);

        assertEquals(2, updated.correctAnswers());
        assertEquals(1, updated.incorrectAnswers());
        assertEquals(3, updated.totalAnswers());
        assertEquals(66.67,
                updated.accuracyPercentage(), 0.01);
    }

    @Test
    void negativeCountsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new QuestionPerformance(-1, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new QuestionPerformance(0, -1));
    }

    @Test
    void updatingStatisticsDoesNotModifyOriginal() {
        QuestionPerformance original =
                new QuestionPerformance(1, 1);

        QuestionPerformance updated =
                original.withAnswer(true);

        assertEquals(1, original.correctAnswers());
        assertEquals(2, updated.correctAnswers());
    }
}
