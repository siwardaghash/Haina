package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class GameConfig {

    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int MAX_BOTS = 3;
    public static final int NAME_MAX_LENGTH = 12;
    

    public static final class PlayerSetup {
        private final String name;
        private final PlayerColor color;
        private final boolean bot;

        public PlayerSetup(String name, PlayerColor color) { this(name, color, false); }

        /** Bonus: {@code bot} is true for a computer player (SRS 2.6 lists bots as an allowed addition). */
        public PlayerSetup(String name, PlayerColor color, boolean bot) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Player name is required");
            }
            if (name.trim().length() > NAME_MAX_LENGTH) {
                throw new IllegalArgumentException("Player name is too long: " + name);
            }
            if (color == null) {
                throw new IllegalArgumentException("Player colour is required");
            }
            this.name = name.trim();
            this.color = color;
            this.bot = bot;
        }

        public String getName()        { return name; }
        public PlayerColor getColor()  { return color; }
        public boolean isBot()         { return bot; }

        @Override
        public String toString() {
            return name + " (" + color.getLabel() + ")";
        }
    }

    public enum GameMode { CLASSIC, TEAMS_2V2 }

    private final GameMode mode;
    private final Difficulty difficulty;
    private final List<PlayerSetup> players;

    public GameConfig(Difficulty difficulty, List<PlayerSetup> players) {
        this(difficulty, players, GameMode.CLASSIC);
    }

    public GameConfig(Difficulty difficulty, List<PlayerSetup> players, GameMode mode) {
        if (mode == null) throw new IllegalArgumentException("Game mode is required");
        if (mode == GameMode.TEAMS_2V2 && (players == null || players.size() != 4))
            throw new IllegalArgumentException("Team mode requires exactly four players");
        if (difficulty == null) {
            throw new IllegalArgumentException("Difficulty is required");
        }
        if (players == null || players.size() < MIN_PLAYERS || players.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException("A game needs " + MIN_PLAYERS + "-" + MAX_PLAYERS + " players");
        }

		Set<String> names = new HashSet<>();
		Set<PlayerColor> colors = EnumSet.noneOf(PlayerColor.class);
		
		int botCount = 0;
		
		for (PlayerSetup p : players) {
		
		    if (!names.add(p.getName().toLowerCase())) {
		        throw new IllegalArgumentException(
		                "Duplicate player name: " + p.getName());
		    }
		
		    if (!colors.add(p.getColor())) {
		        throw new IllegalArgumentException(
		                "Duplicate player colour: " + p.getColor());
		    }
		
		    if (p.isBot()) {
		        botCount++;
		    }
		}
		
		int maxBots = players.size() - 1;

		if (botCount > maxBots) {
		    throw new IllegalArgumentException(
		        "A maximum of " + maxBots +
		        " bots is allowed per game.");
		}

        this.mode = mode;
        this.difficulty = difficulty;
        this.players = Collections.unmodifiableList(new ArrayList<>(players));
    }

    public GameMode getMode() { return mode; }
    public boolean isTeamMode() { return mode == GameMode.TEAMS_2V2; }
    /** Fixed partnerships: RED + YELLOW vs GREEN + BLUE. */
    public static int teamOf(PlayerColor color) {
        if (color == null) throw new IllegalArgumentException("Player colour is required");
        return color == PlayerColor.RED || color == PlayerColor.YELLOW ? 0 : 1;
    }
    public Difficulty getDifficulty()     { return difficulty; }
    public List<PlayerSetup> getPlayers() { return players; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Mode: ").append(mode).append("\nDifficulty: ").append(difficulty.getLabel());
        for (int i = 0; i < players.size(); i++) {
            sb.append("\nPlayer ").append(i + 1).append(": ").append(players.get(i));
        }
        return sb.toString();
    }
}