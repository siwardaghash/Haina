package model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Game setup validation: SRS FR-3, FR-5. */
class GameConfigTest {
    private static GameConfig.PlayerSetup p(String name, PlayerColor c) { return new GameConfig.PlayerSetup(name, c); }

    @Test @DisplayName("FR-3: a game has 2 to 4 players")
    void twoToFourPlayers() {
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Difficulty.EASY, Arrays.asList(p("A", PlayerColor.RED))));
        assertDoesNotThrow(() -> new GameConfig(Difficulty.EASY, Arrays.asList(p("A", PlayerColor.RED), p("B", PlayerColor.GREEN))));
    }

    @Test @DisplayName("FR-5: names cannot be empty or repeated, colours must be unique")
    void namesAndColoursAreUnique() {
        assertThrows(IllegalArgumentException.class, () -> p("  ", PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Difficulty.EASY, Arrays.asList(p("A", PlayerColor.RED), p("a", PlayerColor.GREEN))));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Difficulty.EASY, Arrays.asList(p("A", PlayerColor.RED), p("B", PlayerColor.RED))));
    }

    @Test @DisplayName("Names are at most 12 characters")
    void nameLengthIsLimited() {
        assertThrows(IllegalArgumentException.class, () -> p("ThirteenChars", PlayerColor.RED));
        assertDoesNotThrow(() -> p("TwelveChars!", PlayerColor.RED));
    }

    @Test @DisplayName("Team mode needs exactly four players")
    void teamModeNeedsFourPlayers() {
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Difficulty.EASY,
                Arrays.asList(p("A", PlayerColor.RED), p("B", PlayerColor.GREEN)), GameConfig.GameMode.TEAMS_2V2));
    }

	private java.util.List<GameConfig.PlayerSetup> playersWithBots(
	        int botCount) {
	
	    return Arrays.asList(
	        new GameConfig.PlayerSetup(
	            "Player 1", PlayerColor.RED, botCount >= 1),
	        new GameConfig.PlayerSetup(
	            "Player 2", PlayerColor.GREEN, botCount >= 2),
	        new GameConfig.PlayerSetup(
	            "Player 3", PlayerColor.YELLOW, botCount >= 3),
	        new GameConfig.PlayerSetup(
	            "Player 4", PlayerColor.BLUE, botCount >= 4)
	    );
	}
	
	@Test
	@DisplayName("Bot limit: zero bots is allowed")
	void zeroBotsAllowed() {
	    assertDoesNotThrow(() ->
	        new GameConfig(Difficulty.EASY, playersWithBots(0)));
	}
	
	@Test
	@DisplayName("Bot limit: one bot is allowed")
	void oneBotAllowed() {
	    assertDoesNotThrow(() ->
	        new GameConfig(Difficulty.EASY, playersWithBots(1)));
	}
	
	@Test
	@DisplayName("Bot limit: two bots are allowed")
	void twoBotsAllowed() {
	    assertDoesNotThrow(() ->
	        new GameConfig(Difficulty.EASY, playersWithBots(2)));
	}
	
	@Test
	@DisplayName("Bot limit: three bots are allowed")
	void threeBotsAllowed() {
	    assertDoesNotThrow(() ->
	        new GameConfig(Difficulty.EASY, playersWithBots(3)));
	}
	
	@Test
	@DisplayName("Bot limit: four bots are rejected")
	void fourBotsRejected() {
	    IllegalArgumentException exception = assertThrows(
	        IllegalArgumentException.class,
	        () -> new GameConfig(
	            Difficulty.EASY, playersWithBots(4)));
	
	    assertEquals(
	        "A maximum of 3 bots is allowed per game.",
	        exception.getMessage());
	}
	
	@Test
	@DisplayName("Team Mode: three bots are allowed")
	void teamModeThreeBotsAllowed() {
	    assertDoesNotThrow(() ->
	        new GameConfig(
	            Difficulty.EASY,
	            playersWithBots(3),
	            GameConfig.GameMode.TEAMS_2V2));
	}
	
	@Test
	@DisplayName("Team Mode: four bots are rejected")
	void teamModeFourBotsRejected() {
	    assertThrows(
	        IllegalArgumentException.class,
	        () -> new GameConfig(
	            Difficulty.EASY,
	            playersWithBots(4),
	            GameConfig.GameMode.TEAMS_2V2));
	}

    @Test
    @DisplayName("Two-player game: one bot and one human")
    void twoPlayersWithOneBotAllowed() {
        GameConfig config = new GameConfig(
            Difficulty.EASY,
            Arrays.asList(
                new GameConfig.PlayerSetup(
                    "Bot 1", PlayerColor.RED, true),
                new GameConfig.PlayerSetup(
                    "Human", PlayerColor.GREEN, false)
            ));

        assertEquals(2, config.getPlayers().size());
        assertTrue(config.getPlayers().get(0).isBot());
        assertFalse(config.getPlayers().get(1).isBot());
    }

    @Test
    @DisplayName("Three-player game: two bots and one human")
    void threePlayersWithTwoBotsAllowed() {
        GameConfig config = new GameConfig(
            Difficulty.EASY,
            Arrays.asList(
                new GameConfig.PlayerSetup(
                    "Bot 1", PlayerColor.RED, true),
                new GameConfig.PlayerSetup(
                    "Bot 2", PlayerColor.GREEN, true),
                new GameConfig.PlayerSetup(
                    "Human", PlayerColor.YELLOW, false)
            ));

        assertEquals(3, config.getPlayers().size());
        assertTrue(config.getPlayers().get(0).isBot());
        assertTrue(config.getPlayers().get(1).isBot());
        assertFalse(config.getPlayers().get(2).isBot());
    }

    @Test
    @DisplayName("Bot and human flags are preserved")
    void botAndHumanFlagsArePreserved() {
        GameConfig config = new GameConfig(
            Difficulty.EASY,
            playersWithBots(3));

        assertTrue(config.getPlayers().get(0).isBot());
        assertTrue(config.getPlayers().get(1).isBot());
        assertTrue(config.getPlayers().get(2).isBot());
        assertFalse(config.getPlayers().get(3).isBot());
    }

    @Test
    @DisplayName("Two-player game: two bots are rejected")
    void twoPlayersWithTwoBotsRejected() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GameConfig(
                Difficulty.EASY,
                Arrays.asList(
                    new GameConfig.PlayerSetup(
                        "Bot 1", PlayerColor.RED, true),
                    new GameConfig.PlayerSetup(
                        "Bot 2", PlayerColor.GREEN, true)
                )));
    }

    @Test
    @DisplayName("Three-player game: three bots are rejected")
    void threePlayersWithThreeBotsRejected() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new GameConfig(
                Difficulty.EASY,
                Arrays.asList(
                    new GameConfig.PlayerSetup(
                        "Bot 1", PlayerColor.RED, true),
                    new GameConfig.PlayerSetup(
                        "Bot 2", PlayerColor.GREEN, true),
                    new GameConfig.PlayerSetup(
                        "Bot 3", PlayerColor.YELLOW, true)
                )));
    }



}
