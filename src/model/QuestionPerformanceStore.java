
package model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Permanently stores each player's question results per completed game.
 * Lifetime statistics are calculated by combining all saved games.
 */
public final class QuestionPerformanceStore {

    public static final String HEADER =
            "gameID,player,correct,incorrect";

    private final Path file;

    public QuestionPerformanceStore(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("File path is required");
        }
        this.file = file;
    }

    /**
     * Saves every player's results from a completed game.
     * A game ID can only be saved once.
     */
    public synchronized void append(Game game, long gameId)
            throws IOException {

        if (game == null || !game.isGameOver()) {
            throw new IllegalArgumentException(
                    "Only completed games can be saved");
        }

        Map<String, QuestionPerformance> results =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Game.Player player : game.getPlayers()) {
            results.put(
                    player.getName(),
                    game.getQuestionPerformanceTracker()
                            .getPerformance(player.getName()));
        }

        appendResults(gameId, results);
    }

    /**
     * Writes the results of one game.
     * Package-private for focused storage tests.
     */
    synchronized void appendResults(
            long gameId,
            Map<String, QuestionPerformance> results)
            throws IOException {

        if (gameId <= 0 || results == null) {
            throw new IllegalArgumentException(
                    "Valid game ID and results are required");
        }

        if (containsGameId(gameId)) {
            return;
        }

        StringBuilder output = new StringBuilder();

        for (Map.Entry<String, QuestionPerformance> entry
                : results.entrySet()) {

            String name = entry.getKey();
            QuestionPerformance stats = entry.getValue();

            if (name == null || name.isBlank()
                    || name.contains("\n") || name.contains("\r")
                    || stats == null) {
                throw new IllegalArgumentException(
                        "Invalid player statistics");
            }

            output.append(gameId).append(',')
                    .append(escape(name.strip())).append(',')
                    .append(stats.correctAnswers()).append(',')
                    .append(stats.incorrectAnswers()).append('\n');
        }

        if (output.length() == 0) {
            return;
        }

        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        String prefix =
                Files.exists(file) && Files.size(file) > 0
                        ? ""
                        : HEADER + "\n";

        Files.write(
                file,
                (prefix + output).getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
    }

    /**
     * Returns lifetime statistics for every saved player.
     */
    public synchronized Map<String, QuestionPerformance>
            totalsByPlayer() throws IOException {

        Map<String, QuestionPerformance> totals =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (SavedResult result : readResults()) {

            QuestionPerformance previous =
                    totals.getOrDefault(
                            result.player(),
                            new QuestionPerformance(0, 0));

            totals.put(
                    result.player(),
                    new QuestionPerformance(
                            previous.correctAnswers()
                                    + result.correct(),
                            previous.incorrectAnswers()
                                    + result.incorrect()));
        }

        return Collections.unmodifiableMap(totals);
    }

    /**
     * Returns one player's lifetime statistics.
     */
    public synchronized QuestionPerformance
            performanceFor(String playerName) throws IOException {

        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException(
                    "Player name is required");
        }

        return totalsByPlayer().getOrDefault(
                playerName.strip(),
                new QuestionPerformance(0, 0));
    }

    private boolean containsGameId(long gameId)
            throws IOException {

        for (SavedResult result : readResults()) {
            if (result.gameId() == gameId) {
                return true;
            }
        }

        return false;
    }

    private List<SavedResult> readResults() throws IOException {

        List<SavedResult> results = new ArrayList<>();

        if (!Files.exists(file)) {
            return results;
        }

        List<String> lines =
                Files.readAllLines(file, StandardCharsets.UTF_8);

        if (lines.isEmpty()) {
            return results;
        }

        if (!HEADER.equals(lines.get(0))) {
            throw new IOException(
                    "Question performance CSV header is invalid");
        }

        for (int i = 1; i < lines.size(); i++) {

            List<String> fields =
                    GameHistory.parseCsv(lines.get(i));

            if (fields.size() != 4) {
                continue;
            }

            try {
                long gameId = Long.parseLong(fields.get(0).trim());
                String player = fields.get(1).strip();
                int correct = Integer.parseInt(fields.get(2).trim());
                int incorrect = Integer.parseInt(fields.get(3).trim());

                if (gameId <= 0 || player.isEmpty()
                        || correct < 0 || incorrect < 0) {
                    continue;
                }

                results.add(new SavedResult(
                        gameId, player, correct, incorrect));

            } catch (NumberFormatException ignored) {
                // Skip malformed records.
            }
        }

        return results;
    }

    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private record SavedResult(
            long gameId,
            String player,
            int correct,
            int incorrect) {
    }
}
