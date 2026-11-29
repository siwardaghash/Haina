
package model;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import controller.HistoryRecorder;

class HistoryRecorderQuestionPerformanceTest {

    @TempDir
    Path tempDir;

    @Test
    void recorderAutomaticallySavesHistoryAndQuestionStats()
            throws Exception {

        Fixture f = new Fixture(
                Difficulty.EASY,
                PlayerColor.RED,
                PlayerColor.GREEN);

        // Prepare player 0 to finish on the next move.
        for (int i = 0; i < 3; i++) {
            f.put(0, i, f.piece(0, i).getFinishProgress());
        }

        f.put(0, 3,
                f.piece(0, 3).getFinishProgress() - 2);

        String player = f.player(0).getName();

        f.game.getQuestionPerformanceTracker()
                .recordAnswer(player, true);

        f.game.getQuestionPerformanceTracker()
                .recordAnswer(player, false);

        GameHistory history =
                new GameHistory(tempDir.resolve("history.csv"));

        QuestionPerformanceStore performanceStore =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        HistoryRecorder recorder = new HistoryRecorder(finished -> {

            GameRecord record = history.append(finished);

            performanceStore.append(
                    finished, record.getGameId());
        });

        f.game.addObserver(recorder);

        // Finish the game. The observer should save automatically.
        f.roll(2);
        f.game.move(3);

        assertTrue(f.game.isGameOver());
        assertTrue(recorder.isSaved());
        assertNull(recorder.getError());

        QuestionPerformance stats =
                performanceStore.performanceFor(player);

        assertEquals(1, stats.correctAnswers());
        assertEquals(1, stats.incorrectAnswers());

        assertEquals(1, history.readRecords().size());

        // Simulate another notification for the same finished game.
        recorder.gameChanged(f.game);

        assertEquals(1, history.readRecords().size());

        assertEquals(1,
                performanceStore.performanceFor(player)
                        .correctAnswers());

        assertEquals(1,
                performanceStore.performanceFor(player)
                        .incorrectAnswers());
    }
}
