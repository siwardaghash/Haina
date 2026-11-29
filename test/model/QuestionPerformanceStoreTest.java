
package model;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class QuestionPerformanceStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void accumulatesResultsAcrossMultipleGames() throws IOException {
        Path file = tempDir.resolve("question-performance.csv");

        QuestionPerformanceStore store =
                new QuestionPerformanceStore(file);

        store.appendResults(1,
                Map.of("Joelle", new QuestionPerformance(2, 1)));

        store.appendResults(2,
                Map.of("Joelle", new QuestionPerformance(3, 0)));

        QuestionPerformance stats =
                store.performanceFor("Joelle");

        assertEquals(5, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());
        assertEquals(6, stats.totalAnswers());

        assertEquals(83.33,
                stats.accuracyPercentage(), 0.01);
    }

    @Test
    void statisticsSurviveCreatingANewStore() throws IOException {
        Path file = tempDir.resolve("question-performance.csv");

        QuestionPerformanceStore firstStore =
                new QuestionPerformanceStore(file);

        firstStore.appendResults(1,
                Map.of("Joelle", new QuestionPerformance(4, 2)));

        QuestionPerformanceStore reopenedStore =
                new QuestionPerformanceStore(file);

        QuestionPerformance stats =
                reopenedStore.performanceFor("Joelle");

        assertEquals(4, stats.correctAnswers());
        assertEquals(2, stats.incorrectAnswers());
    }

    @Test
    void playersHaveIndependentLifetimeStatistics() throws IOException {
        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        store.appendResults(1, Map.of(
                "Joelle", new QuestionPerformance(5, 1),
                "Lady", new QuestionPerformance(3, 2)));

        assertEquals(5,
                store.performanceFor("Joelle").correctAnswers());

        assertEquals(3,
                store.performanceFor("Lady").correctAnswers());
    }

    @Test
    void sameGameCannotBeSavedTwice() throws IOException {
        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        store.appendResults(1,
                Map.of("Joelle", new QuestionPerformance(2, 1)));

        store.appendResults(1,
                Map.of("Joelle", new QuestionPerformance(10, 0)));

        QuestionPerformance stats =
                store.performanceFor("Joelle");

        assertEquals(2, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());
    }

    @Test
    void playerNamesAreCaseInsensitiveAcrossGames() throws IOException {
        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        store.appendResults(1,
                Map.of("Joelle", new QuestionPerformance(2, 1)));

        store.appendResults(2,
                Map.of("JOELLE", new QuestionPerformance(3, 0)));

        QuestionPerformance stats =
                store.performanceFor("joelle");

        assertEquals(5, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());
    }

    @Test
    void unknownPlayerHasZeroStatistics() throws IOException {
        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        QuestionPerformance stats =
                store.performanceFor("Layan");

        assertEquals(0, stats.correctAnswers());
        assertEquals(0, stats.incorrectAnswers());
        assertEquals(0, stats.totalAnswers());
    }
}
