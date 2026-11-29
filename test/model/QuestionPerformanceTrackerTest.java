
package model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.Test;

class QuestionPerformanceTrackerTest {

    @Test
    void playersHaveIndependentStatistics() {
        QuestionPerformanceTracker tracker =
                new QuestionPerformanceTracker();

        tracker.recordAnswer("Joelle", true);
        tracker.recordAnswer("Lady", false);

        assertEquals(1,
                tracker.getPerformance("Joelle").correctAnswers());

        assertEquals(0,
                tracker.getPerformance("Joelle").incorrectAnswers());

        assertEquals(1,
                tracker.getPerformance("Lady").incorrectAnswers());
    }

    @Test
    void multipleAnswersAccumulateForSamePlayer() {
        QuestionPerformanceTracker tracker =
                new QuestionPerformanceTracker();

        tracker.recordAnswer("Joelle", true);
        tracker.recordAnswer("Joelle", true);
        tracker.recordAnswer("Joelle", false);
        tracker.recordAnswer("Joelle", true);
        tracker.recordAnswer("Joelle", true);
        tracker.recordAnswer("Joelle", true);

        QuestionPerformance stats =
                tracker.getPerformance("Joelle");

        assertEquals(5, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());
        assertEquals(6, stats.totalAnswers());

        assertEquals(83.33,
                stats.accuracyPercentage(), 0.01);
    }

    @Test
    void playerNamesAreCaseInsensitive() {
        QuestionPerformanceTracker tracker =
                new QuestionPerformanceTracker();

        tracker.recordAnswer("Joelle", true);
        tracker.recordAnswer("JOELLE", false);
        tracker.recordAnswer("joelle", true);

        QuestionPerformance stats =
                tracker.getPerformance("Joelle");

        assertEquals(2, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());
    }

    @Test
    void unknownPlayerStartsWithZeroStatistics() {
        QuestionPerformanceTracker tracker =
                new QuestionPerformanceTracker();

        QuestionPerformance stats =
                tracker.getPerformance("Layan");

        assertEquals(0, stats.correctAnswers());
        assertEquals(0, stats.incorrectAnswers());
        assertEquals(0, stats.totalAnswers());
        assertEquals(0.0, stats.accuracyPercentage());
    }

    @Test
    void playerNamesCannotBeNullOrBlank() {
        QuestionPerformanceTracker tracker =
                new QuestionPerformanceTracker();

        assertThrows(IllegalArgumentException.class,
                () -> tracker.recordAnswer(null, true));

        assertThrows(IllegalArgumentException.class,
                () -> tracker.recordAnswer("  ", true));
    }

    @Test
    void returnedStatisticsMapIsReadOnlySnapshot() {
        QuestionPerformanceTracker tracker =
                new QuestionPerformanceTracker();

        tracker.recordAnswer("Joelle", true);

        Map<String, QuestionPerformance> snapshot =
                tracker.getAll();

        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.put(
                        "Lady", new QuestionPerformance(0, 0)));

        tracker.recordAnswer("Joelle", false);

        assertEquals(0,
                snapshot.get("Joelle").incorrectAnswers());

        assertEquals(1,
                tracker.getPerformance("Joelle").incorrectAnswers());
    }
}
