
package model;


/**
 * Represents one question answered by a player.
 * The game ID will be associated when the completed
 * game's details are saved.
 */
public record QuestionAnswerDetail(
        String playerName,
        String questionId,
        String questionText,
        String difficulty,
        String selectedAnswer,
        String correctAnswer,
        boolean correct
) {
}
