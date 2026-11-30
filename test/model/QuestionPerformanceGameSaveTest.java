
package model;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.util.List;
import controller.HistoryRecorder;

class QuestionPerformanceGameSaveTest {

    @TempDir
    Path tempDir;

    private Fixture createFinishedGame() {
        Fixture f = new Fixture(
                Difficulty.EASY,
                PlayerColor.RED,
                PlayerColor.GREEN);

        for (int i = 0; i < 3; i++) {
            f.put(0, i, f.piece(0, i).getFinishProgress());
        }

        f.put(0, 3,
                f.piece(0, 3).getFinishProgress() - 2);

        f.roll(2);
        f.game.move(3);

        assertTrue(f.game.isGameOver());

        return f;
    }

    @Test
    void savesEveryPlayerFromCompletedGame() throws Exception {
        Fixture f = createFinishedGame();

        String winner = f.game.getPlayers().get(0).getName();
        String otherPlayer = f.game.getPlayers().get(1).getName();

        f.game.getQuestionPerformanceTracker()
                .recordAnswer(winner, true);

        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        store.append(f.game, 101);

        assertEquals(1,
                store.performanceFor(winner).correctAnswers());

        assertEquals(0,
                store.performanceFor(winner).incorrectAnswers());

        assertEquals(0,
                store.performanceFor(otherPlayer).totalAnswers());
    }

    @Test
    void unfinishedGameCannotBeSaved() {
        Fixture f = new Fixture(
                Difficulty.EASY,
                PlayerColor.RED,
                PlayerColor.GREEN);

        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        assertThrows(IllegalArgumentException.class,
                () -> store.append(f.game, 102));
    }

    @Test
    void completedGameCannotBeCountedTwice() throws Exception {
        Fixture f = createFinishedGame();

        String player = f.game.getPlayers().get(0).getName();

        f.game.getQuestionPerformanceTracker()
                .recordAnswer(player, true);

        QuestionPerformanceStore store =
                new QuestionPerformanceStore(
                        tempDir.resolve("question-performance.csv"));

        store.append(f.game, 103);

        f.game.getQuestionPerformanceTracker()
                .recordAnswer(player, true);

        store.append(f.game, 103);

        assertEquals(1,
                store.performanceFor(player).correctAnswers());
    }

	@Test
	void savesEncryptedQuestionDetailsWhenGameEnds() throws Exception {
	
	    Fixture f = new Fixture(
	            Difficulty.EASY,
	            PlayerColor.RED,
	            PlayerColor.GREEN);
	
	    String player = f.game.getPlayers().get(0).getName();
	
	    // Simulate one recorded question answer.
	    QuestionAnswerDetail answer = new QuestionAnswerDetail(
	            player,
	            "Q1",
	            "Which data structure follows FIFO?",
	            "easy",
	            "Queue",
	            "Queue",
	            true
	    );
	
	    f.game.getQuestionPerformanceTracker().recordDetail(answer);
	
	    // Prepare the game so the next move wins.
	    for (int i = 0; i < 3; i++) {
	        f.put(0, i, f.piece(0, i).getFinishProgress());
	    }
	
	    f.put(0, 3, f.piece(0, 3).getFinishProgress() - 2);
	
	    Path file = tempDir.resolve("question-answer-details.dat");
	
	    QuestionAnswerDetailStore store =
	            new QuestionAnswerDetailStore(file);
	
	    // Register the same observer used by GameController.
	    HistoryRecorder recorder = new HistoryRecorder(
	            finished -> store.append(finished, 104));
	
	    f.game.addObserver(recorder);
	
	    // Finish the game.
	    f.roll(2);
	    f.game.move(3);
	
	    // Verify completion and automatic saving.
	    assertTrue(f.game.isGameOver());
	    assertTrue(recorder.isSaved());
	    assertNull(recorder.getError());
	    assertTrue(Files.exists(file));
	
	    // Load the encrypted data.
	    List<QuestionAnswerDetailStore.SavedAnswer> saved =
	            new QuestionAnswerDetailStore(file).detailsFor(player);
	
	    assertEquals(1, saved.size());
	    assertEquals(104, saved.get(0).gameId());
	    assertEquals(answer, saved.get(0).detail());
	}

}
