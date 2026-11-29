
package model;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tracks question performance separately for each player.
 * Player names are matched without case sensitivity.
 */
public final class QuestionPerformanceTracker {

    private final Map<String, QuestionPerformance> byPlayer =
            new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    /**
     * Records one correct or incorrect answer for a player.
     */
    public void recordAnswer(String playerName, boolean correct) {
        String name = validateName(playerName);

        QuestionPerformance current = getPerformance(name);
        byPlayer.put(name, current.withAnswer(correct));
    }

    /**
     * Returns a player's current statistics.
     * Players without answers receive zero statistics.
     */
    public QuestionPerformance getPerformance(String playerName) {
        String name = validateName(playerName);

        return byPlayer.getOrDefault(
                name, new QuestionPerformance(0, 0));
    }

    /**
     * Returns a read-only snapshot of all player statistics.
     */
    public Map<String, QuestionPerformance> getAll() {
        Map<String, QuestionPerformance> snapshot =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        snapshot.putAll(byPlayer);

        return Collections.unmodifiableMap(snapshot);
    }

    private String validateName(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException(
                    "Player name is required");
        }
        return playerName.strip();
    }
}
