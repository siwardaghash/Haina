
package model;

import java.io.*;
import java.nio.file.*;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores individual question answers from completed games.
 * Data is encrypted using SysData's AES-GCM implementation.
 */
public final class QuestionAnswerDetailStore {

    private static final int VERSION = 1;
    private final Path file;

    public record SavedAnswer(
            long gameId,
            QuestionAnswerDetail detail) {
    }

    private record SavedGame(
            long gameId,
            List<QuestionAnswerDetail> answers) {
    }

    public QuestionAnswerDetailStore(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("File path is required");
        }
        this.file = file;
    }

	/**
	 * Saves the details of one completed game.
	 */
	public synchronized void append(Game game, long gameId)
	        throws IOException {
	
	    if (game == null || !game.isGameOver() || gameId <= 0) {
	        throw new IllegalArgumentException(
	                "A completed game and valid ID are required");
	    }
	
	    appendDetails(
	            gameId,
	            game.getQuestionPerformanceTracker().getAllDetails()
	    );
	}
	
	/**
	 * Saves question details directly.
	 * Package-private for focused storage tests.
	 */
	synchronized void appendDetails(
	        long gameId,
	        List<QuestionAnswerDetail> answers)
	        throws IOException {
	
	    if (gameId <= 0 || answers == null) {
	        throw new IllegalArgumentException(
	                "Valid game ID and answers are required");
	    }
	
	    List<SavedGame> games = readGames();
	
	    // Prevent duplicate game records.
	    for (SavedGame saved : games) {
	        if (saved.gameId() == gameId) {
	            return;
	        }
	    }
	
	    games.add(new SavedGame(gameId, List.copyOf(answers)));
	
	    writeGames(games);
	}


    /**
     * Returns saved answers for a specific player.
     */
    public synchronized List<SavedAnswer> detailsFor(
            String playerName) throws IOException {

        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException(
                    "Player name is required");
        }

        String name = playerName.strip();
        List<SavedAnswer> results = new ArrayList<>();

        for (SavedGame game : readGames()) {
            for (QuestionAnswerDetail detail : game.answers()) {
                if (detail.playerName().equalsIgnoreCase(name)) {
                    results.add(new SavedAnswer(game.gameId(), detail));
                }
            }
        }

        return Collections.unmodifiableList(results);
    }

    private List<SavedGame> readGames() throws IOException {

        List<SavedGame> games = new ArrayList<>();

        if (!Files.exists(file)) {
            return games;
        }

        byte[] plain;

        try {
            plain = SysData.decrypt(Files.readAllBytes(file));
        } catch (GeneralSecurityException | IOException ex) {
            throw new IOException(
                    "Cannot decrypt question answer details", ex);
        }

        try (DataInputStream in = new DataInputStream(
                new ByteArrayInputStream(plain))) {

            if (in.readInt() != VERSION) {
                throw new IOException("Unsupported details format");
            }

            int gameCount = in.readInt();

            if (gameCount < 0 || gameCount > 100000) {
                throw new IOException("Invalid game count");
            }

            for (int i = 0; i < gameCount; i++) {

                long gameId = in.readLong();
                int count = in.readInt();

                if (gameId <= 0 || count < 0 || count > 100000) {
                    throw new IOException("Invalid saved game");
                }

                List<QuestionAnswerDetail> answers =
                        new ArrayList<>();

                for (int j = 0; j < count; j++) {
                    answers.add(new QuestionAnswerDetail(
                            in.readUTF(),
                            in.readUTF(),
                            in.readUTF(),
                            in.readUTF(),
                            in.readUTF(),
                            in.readUTF(),
                            in.readBoolean()
                    ));
                }

                games.add(new SavedGame(gameId, answers));
            }

            if (in.available() != 0) {
                throw new IOException("Unexpected data in details file");
            }
        }

        return games;
    }

    private void writeGames(List<SavedGame> games)
            throws IOException {

        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        try (DataOutputStream out =
                new DataOutputStream(buffer)) {

            out.writeInt(VERSION);
            out.writeInt(games.size());

            for (SavedGame game : games) {

                out.writeLong(game.gameId());
                out.writeInt(game.answers().size());

                for (QuestionAnswerDetail detail : game.answers()) {
                    out.writeUTF(detail.playerName());
                    out.writeUTF(detail.questionId());
                    out.writeUTF(detail.questionText());
                    out.writeUTF(detail.difficulty());
                    out.writeUTF(detail.selectedAnswer());
                    out.writeUTF(detail.correctAnswer());
                    out.writeBoolean(detail.correct());
                }
            }
        }

        byte[] encrypted;

        try {
            encrypted = SysData.encrypt(buffer.toByteArray());
        } catch (GeneralSecurityException ex) {
            throw new IOException(
                    "Cannot encrypt question answer details", ex);
        }

        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());

        Path temporary = Files.createTempFile(
                target.getParent(), "question-details-", ".tmp");

        try {
            Files.write(temporary, encrypted);

            try {
                Files.move(temporary, target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, target,
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
