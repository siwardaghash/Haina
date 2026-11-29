
package model;

/**
 * Stores a player's question performance.
 * Each instance is an immutable statistics snapshot.
 */
public record QuestionPerformance(
        int correctAnswers,
        int incorrectAnswers) {

    public QuestionPerformance {
        if (correctAnswers < 0 || incorrectAnswers < 0) {
            throw new IllegalArgumentException(
                    "Answer counts cannot be negative");
        }
    }

    public int totalAnswers() {
        return correctAnswers + incorrectAnswers;
    }

    public double accuracyPercentage() {
        int total = totalAnswers();
        return total == 0 ? 0.0
                : (100.0 * correctAnswers) / total;
    }

    public QuestionPerformance withAnswer(boolean correct) {
        return correct
                ? new QuestionPerformance(correctAnswers + 1, incorrectAnswers)
                : new QuestionPerformance(correctAnswers, incorrectAnswers + 1);
    }
}
