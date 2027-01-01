package view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import model.Game;
import model.GameObserver;
import model.Piece;
import model.Board;
import model.GameConfig;
import model.PlayerColor;
import model.Question;
import controller.GameController;
import java.util.Random;

/** Polished responsive board view; all rules remain in model.Game. */
public final class GameBoardScreen extends NeonScreen {
    private static final long serialVersionUID = 1L;
    private static final Color INK = new Color(245, 248, 255);
    private static final Color MUTED = new Color(166, 184, 217);
    private static final Color GOLD = new Color(255, 199, 92);
    /** Width of the turn / dice / message panel on the right of the board. */
    private static final int SIDE_WIDTH = 320;
    private final GameController controller;
    private final Game game;           // read only: every action goes through the controller
    private final model.Difficulty difficulty;
    private boolean resultShown; 
    private final Runnable onBackToMenu;
    private final BoardCanvas canvas;
    private final NeonButton suggestMoveButton = new NeonButton(
            "Suggest Move", Theme.VIOLET, NeonButton.Glyph.DICE, null);
    private String suggestedMoveMessage;
    private final JTextPane status;
    private final DiceView dice;
    private final DiceView extraDice;
    private final JLabel extraCaption;
    private boolean animating;
    /** Bonus: the player whose action is being resolved is a bot (the turn may pass before its windows). */
    private boolean actorIsBot;
    /** The name of the player whose action is being shown (the turn may already have passed). */
    private String actorName = "";
    private boolean botScheduled;
    private boolean lastRollBonus;
    private final Random effects = new Random();
    private JLabel movementInfo;
    private final JLabel playerTag;
    private final PointerArrow dicePointer = new PointerArrow();
    /** Each player sees the pointing arrows while learning (first roll, first moves); then only the glow stays. */
    private static final int POINTER_MOVES = 3;
    private final java.util.Set<PlayerColor> rolledOnce = java.util.EnumSet.noneOf(PlayerColor.class);
    private final java.util.Map<PlayerColor, Integer> movesMade = new java.util.EnumMap<>(PlayerColor.class);
    /** Explains a roll that could not be used; shown until the next roll. */
    private String notice;
    private boolean captureSoundPending;
    private final Timer hintTimer;
    /** FR-9: the total game time, updated every second. */
    private final JLabel gameClock = new JLabel("", SwingConstants.CENTER);
    private final Timer clockTimer = new Timer(1000, e -> updateClock());
    
    private final Runnable onRematch;
    
    /** Bonus: the "achievement unlocked" banner over the board. */
    private final TrophyBanner trophyBanner = new TrophyBanner();

    /** Convenience for tests: a new game controller for this board. */
    public GameBoardScreen(GameConfig config, Board board, Runnable onBackToMenu) {
        this(new GameController(config, board), onBackToMenu);
    }

    public GameBoardScreen(GameController controller, Runnable onBackToMenu) {
        this(controller, onBackToMenu, null);
    }

    public GameBoardScreen(GameController controller, Runnable onBackToMenu,
                           Runnable onRematch) {
        this.onRematch = onRematch;
        this.onBackToMenu = onBackToMenu;
        this.controller = controller;
        GameConfig config = controller.getConfig();
        Board board = controller.getBoard();
        game = controller.getGame();
        difficulty = config.getDifficulty();
        if (controller.getBankError() != null)
            Theme.neonMessage(this, "Question bank error",
                    "Question bank could not be loaded: " + controller.getBankError(), Theme.RED);
        setLayout(new BorderLayout(12, 8));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 26, 17, 26));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setBorder(BorderFactory.createEmptyBorder(4, 0, 6, 0));
        JLabel title = new JLabel("LUDO  /  CODE QUEST");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setFont(new Font("SansSerif", Font.BOLD, 29));
        title.setForeground(INK);
        JLabel subtitle = new JLabel(config.getDifficulty().getLabel().toUpperCase()
                + " MODE   •   " + config.getPlayers().size() + " PLAYERS");
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subtitle);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.add(heading, BorderLayout.CENTER);

        // Painted by FancyButton: the Mac look and feel ignores a plain JButton's background colour.
        NeonButton exitButton = new NeonButton(
        	    "Exit Game", Theme.RED, NeonButton.Glyph.BACK, null);

        	exitButton.setChevron(false);
        	exitButton.setPreferredSize(new Dimension(184, 64));
        	exitButton.setFocusable(false);
        	
        exitButton.addActionListener(e -> {
        	showExitConfirmation();
        });

        // Music and sound toggle. Use the screen's existing custom-painted button,
        // avoiding unsupported NeonButton.Glyph values (SOUND / NONE).
        NeonButton soundButton = new NeonButton(
                Sound.isMuted() ? "Sound Off" : "Sound On",
                Theme.VIOLET, NeonButton.Glyph.SOUND, null);

        soundButton.setChevron(false);
        soundButton.setPreferredSize(new Dimension(184, 64));
        soundButton.setFocusable(false);

        soundButton.addActionListener(e -> {
            Sound.setMuted(!Sound.isMuted());
            soundButton.setText(Sound.isMuted() ? "Sound Off" : "Sound On");
            soundButton.repaint();
        });
        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topButtons.setOpaque(false);
        topButtons.add(soundButton);
        topButtons.add(exitButton);
        topBar.add(topButtons, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        canvas = new BoardCanvas(board, config, game);
        RoundedCard boardCard = new RoundedCard(Theme.GLASS, 30);
        boardCard.setLayout(new BorderLayout());
        boardCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        boardCard.add(canvas, BorderLayout.CENTER);
        add(new JLayer<>(boardCard, trophyBanner), BorderLayout.CENTER);   // the banner is drawn over the board

        // The turn, clock, dice and messages sit in a panel on the right, so the board gets the full height.
        RoundedCard controls = new RoundedCard(Theme.GLASS, 28);
        controls.setLayout(new GridBagLayout());
        controls.setBorder(BorderFactory.createEmptyBorder(18, 16, 18, 16));
        controls.setPreferredSize(new Dimension(SIDE_WIDTH, 10));
        playerTag = new JLabel("", SwingConstants.LEFT) {
        	@Override
        	protected void paintComponent(Graphics g) {
        	    Graphics2D g2 = (Graphics2D) g.create();
        	    Theme.applyQuality(g2);

        	    Color accent = getBackground();

        	    int h = Math.min(52, getHeight() - 8);
        	    int y = (getHeight() - h) / 2;

        	    // Dark glass background
        	    g2.setColor(new Color(12, 17, 38, 235));
        	    g2.fillRoundRect(1, y, getWidth() - 3, h, 22, 22);

        	    // Thin border matching the player's color
        	    g2.setColor(new Color(
        	        accent.getRed(),
        	        accent.getGreen(),
        	        accent.getBlue(),
        	        190
        	    ));
        	    g2.setStroke(new BasicStroke(1.5f));
        	    g2.drawRoundRect(1, y, getWidth() - 3, h, 22, 22);

        	    g2.dispose();
        	    super.paintComponent(g);
        	}
        };
        // Same font and border as refresh() uses, so the tag is wide enough from the start.
        playerTag.setFont(new Font("SansSerif", Font.BOLD, 22));
        playerTag.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        gameClock.setForeground(Theme.TEXT);
        gameClock.setFont(Theme.semibold(17f));
        gameClock.setToolTipText("Total game time");
        updateClock();
        dice = new DiceView();
        dice.setForeground(new Color(24, 36, 60));
        dice.setOpaque(false);
        dice.setPreferredSize(new Dimension(66, 66));

        movementInfo = new JLabel("", SwingConstants.CENTER);
        movementInfo.setForeground(Theme.MUTED);
        movementInfo.setFont(Theme.semibold(14f));
        // Wide enough for the longest text, "6 × (ULTRA 6 − 1) = 30 STEPS".
        movementInfo.setPreferredSize(new Dimension(300, 40));
        
        extraDice = new DiceView();
        extraDice.setPreferredSize(new Dimension(66, 66));
        extraDice.setTint(new Color(255, 214, 120));
        extraCaption = caption(config.getDifficulty().hasUltraBoostDie() ? "ULTRA" : "BOOST");

        // The dice themselves are the roll control.
        MouseAdapter rollOnClick = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (canRoll() && !controller.isBotTurn()) rollAnimated(); }
        };
        dice.addMouseListener(rollOnClick);
        extraDice.addMouseListener(rollOnClick);

        JPanel tray = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        tray.setOpaque(false);
        tray.add(dicePointer);
        tray.add(withCaption(dice, caption("STEP")));
        tray.add(withCaption(extraDice, extraCaption));

        movementInfo.setPreferredSize(new Dimension(SIDE_WIDTH - 32, 40));
        // Space rolls the dice, like a click on the dice (prototype feedback).
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "rollDice");
        getActionMap().put("rollDice", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { if (canRoll() && !controller.isBotTurn()) rollAnimated(); }
        });
        canvas.setOnPieceClicked(index -> {
            if (controller.isBotTurn()) return;                       // the bot plays its own turn
            if (game.isAwaitingSurpriseTarget()) chooseSurpriseTarget(index / 4, index % 4);
            else moveAnimated(index);
        });
        canvas.setOnStuckPieceClicked(index -> { if (!controller.isBotTurn()) explainStuckPiece(index); });

        // Only the dice and the arrow are repainted here, and only while a roll is awaited.
        hintTimer = new Timer(90, e -> {
            if (!canRoll()) return;
            dicePointer.bounce += .45;
            dice.pulse += .35;
            extraDice.pulse += .35;
            dicePointer.repaint();
            dice.repaint();
            extraDice.repaint();
        });
        // The message wraps to the width of the side panel, centred, so long messages are never cut.
        status = new JTextPane() {
            private static final long serialVersionUID = 1L;
            @Override public void setText(String text) {
                super.setText(text);
                javax.swing.text.SimpleAttributeSet centre = new javax.swing.text.SimpleAttributeSet();
                javax.swing.text.StyleConstants.setAlignment(centre, javax.swing.text.StyleConstants.ALIGN_CENTER);
                javax.swing.text.StyleConstants.setLineSpacing(centre, 0.15f);
                getStyledDocument().setParagraphAttributes(0, getDocument().getLength(), centre, false);
            }
        };
        status.setEditable(false);
        status.setFocusable(false);
        status.setOpaque(false);
        status.setHighlighter(null);
        status.setForeground(MUTED);
        status.setFont(new Font("SansSerif", Font.PLAIN, 13));
        // Fixed sizes: a long message must not make the layout squeeze the dice away.
        status.setPreferredSize(new Dimension(SIDE_WIDTH - 32, 120));
        status.setMinimumSize(new Dimension(SIDE_WIDTH - 32, 60));
        tray.setMinimumSize(tray.getPreferredSize());
        movementInfo.setMinimumSize(movementInfo.getPreferredSize());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 14, 0);
        controls.add(playerTag, c);
        c.fill = GridBagConstraints.NONE;
        controls.add(gameClock, c);
        c.insets = new Insets(10, 0, 6, 0);
        controls.add(tray, c);
        c.insets = new Insets(0, 0, 10, 0);
        controls.add(movementInfo, c);
        suggestMoveButton.setChevron(false);
        suggestMoveButton.setFocusable(false);
        suggestMoveButton.setPreferredSize(new Dimension(230, 52));
        suggestMoveButton.setEnabled(false);
        suggestMoveButton.setToolTipText("Get a recommendation for an available move");
        suggestMoveButton.addActionListener(e -> showSuggestedMove());
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 12, 0);
        controls.add(suggestMoveButton, c);
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;                                   // the message takes the rest of the height
        c.insets = new Insets(4, 0, 0, 0);
        controls.add(status, c);
        add(controls, BorderLayout.EAST);
        refresh();
    }

    /** Hook: start watching the game, the timers and the music when the board is shown. */
    @Override protected void onShown() {
        game.addObserver(observer);
        hintTimer.start(); clockTimer.start(); Sound.startMusic();
    }

    /** Hook: stop everything onShown started when the board is removed. */
    @Override protected void onHidden() {
        game.removeObserver(observer);
        hintTimer.stop(); clockTimer.stop(); Sound.stopMusic();
    }

    /**
     * Observer (MVC): the model tells this screen after every action. The turn, dice and message
     * panel follow it at once, unless an animation is running: then it is updated when the
     * animation ends, so the panel does not run ahead of the piece that is still walking.
     */
    private final GameObserver observer = changed -> SwingUtilities.invokeLater(() -> {
        if (!animating) refreshPanel();
    });

    private void updateClock() {
        long sec = game.getDurationSeconds();   // stops counting when the game is over
        gameClock.setText(String.format("GAME TIME  %02d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60));
    }

    private boolean canRoll() {
        return !animating && !game.isGameOver() && !game.isAwaitingPiece()
                && game.getPendingQuestion() == null && !game.isAwaitingSurpriseTarget();
    }

    private static JLabel caption(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(MUTED);
        label.setFont(new Font("SansSerif", Font.BOLD, 10));
        return label;
    }

    private static JPanel withCaption(JComponent die, JLabel label) {
        JPanel box = new JPanel(new BorderLayout(0, 2));
        box.setOpaque(false);
        box.add(die, BorderLayout.CENTER);
        box.add(label, BorderLayout.SOUTH);
        return box;
    }

    /** The model decides the result first; the dice only tumble before showing it. */
    private void rollAnimated() {
        if (!canRoll()) return;
        suggestedMoveMessage = null;
        canvas.setSuggestedPiece(-1);
        Game.Player roller = game.getCurrentPlayer();
        rolledOnce.add(roller.getColor());
        boolean allInCastle = true;
        for (Piece p : roller.getPieces()) if (!p.isInCastle() && !p.isFinished()) allInCastle = false;
        lastRollBonus = game.isBonusRollReady();
        controller.roll();
        Sound.roll();
        notice = explainUnusedRoll(roller, allInCastle);
        boolean thirdSix = game.getMessage().contains("third 6");
        if (thirdSix) botPause = 2600;                   // give everyone time to read it
        java.util.List<Runnable> blockMessages = new java.util.ArrayList<>();
        if (notice != null)
            for (Piece p : roller.getPieces()) {
                int block = game.getBlockAhead(p);
                if (block >= 0) blockMessages.add(() -> sayBlock(p, block, "Double Block: can't pass"));
            }
        animating = true;
        setControlsEnabled(false);
        boolean showExtra = game.getExtraDie() > 0;
        extraDice.getParent().setVisible(showExtra);
        final int[] tick = {0};
        Timer timer = new Timer(45, null);
        timer.addActionListener(e -> {
            tick[0]++;
            double wobble = (effects.nextDouble() - .5) * .9;
            dice.showFace(effects.nextInt(6) + 1, wobble);
            if (showExtra) extraDice.showFace(effects.nextInt(difficulty.hasUltraBoostDie() || lastRollBonus ? 6 : 3) + 1, -wobble);
            if (tick[0] >= 7) {
                timer.stop();
                animating = false;
                if (!isShowing()) return;            // the player left the game while the dice rolled
                refresh();
                blockMessages.forEach(Runnable::run);
             // Automatically move when there is exactly one legal choice.
                if (game.isAwaitingPiece()) {
                    int onlyMovablePiece = -1;
                    int legalMoves = 0;

                    for (int i = 0; i < game.getCurrentPlayer().getPieces().size(); i++) {
                        if (game.canMove(i)) {
                            legalMoves++;
                            onlyMovablePiece = i;
                        }
                    }

                    if (legalMoves == 1) {
                        moveAnimated(onlyMovablePiece);
                    }
                }
                // While a piece walks, refresh() schedules the bot at the end, after any message was closed.
                if (!animating) scheduleBot(550);
            }
        });
        timer.start();
    }

    /** Null when the roll can be used; otherwise says in plain words why nothing moved. */
    private String explainUnusedRoll(Game.Player roller, boolean allInCastle) {
        if (game.isAwaitingPiece() || game.isGameOver()) return null;
        boolean turnPassed = game.getCurrentPlayer() != roller;
        String extraName = difficulty.hasUltraBoostDie() || lastRollBonus ? "ULTRA" : "BOOST";
        int step = game.getStepDie();
        // When every other player has to skip this turn, the same player plays again: say why.
        String again = "  The other players skip this turn, so " + roller.getName() + " plays again.";
        if (game.getMessage().contains("third 6"))
            return "THIRD 6 IN A ROW! " + roller.getName() + " loses the turn and no piece moves (FR-14)."
                    + (turnPassed ? "  Turn passes to " + game.getCurrentPlayer().getName() + "." : again);
        String rolled = roller.getName() + " rolled " + step
                + (game.getExtraDie() > 0 ? " and " + game.getExtraDie() + " on the " + extraName + " die" : "") + ". ";
        String reason;
        if (allInCastle && step != 6) reason = "All pieces are in the castle, and only a 6 brings a piece out.";
        else if (game.getSteps() == 0) reason = "A 1 on the " + extraName + " die means 0 steps.";
        else reason = "No piece can move " + game.getSteps() + " step(s).";
        String next = turnPassed ? "  Turn passes to " + game.getCurrentPlayer().getName() + "."
                : game.getMessage().contains("grants another roll") ? "  A 6 gives another roll." : again;
        return rolled + reason + next;
    }

    /**
     * Moves in the model, then walks the piece square by square to where the dice took it.
     * If it landed on a special square, the result is explained first and then walked too.
     */
    private void moveAnimated(int index) {
        if (animating || !game.isAwaitingPiece() || !game.canMove(index)) return;
        suggestedMoveMessage = null;
        canvas.setSuggestedPiece(-1);
        actorIsBot = game.getCurrentPlayer().isBot();
        actorName = game.getCurrentPlayer().getName();
        movesMade.merge(game.getCurrentPlayer().getColor(), 1, Integer::sum);
        notice = null;
        Piece piece = game.getCurrentPlayer().getPieces().get(index);
        java.util.Map<Piece, Integer> atStart = positions();
        int before = piece.getProgress();
        int block = game.getBlockAhead(piece);
        controller.move(index);
        captureSoundPending = game.getMessage().contains("Captured");
        boolean stopped = game.getMessage().contains("Double Block");
        boolean captured = captureSoundPending;
        int landing = game.getLastLanding();
        // Where everything stands once the dice move is walked (before any surprise moved it again).
        java.util.Map<Piece, Integer> atLanding = new java.util.HashMap<>(atStart);
        atLanding.put(piece, landing);
        walk(piece, before, landing, () -> {
            announceLanding(piece, landing, captured);
            if (stopped && block >= 0) sayBlock(piece, block, "Double Block: can't pass");
            afterMove(atLanding);
        });
    }

    /**
     * Bonus: small messages right at the square where a special rule just happened:
     * a capture, a new Double Block, or a safe square where nobody can be captured.
     */
    private void announceLanding(Piece piece, int landing, boolean captured) {
    	if (landing == piece.getFinishProgress()) {
    	    canvas.say(piece, landing, "★ PIECE HOME!",
    	            BoardCanvas.playerColor(piece.getColor()));
    	    Sound.win();
    	    return;
    	}
        if (landing < 0 || landing >= piece.getCommonLength()) return;
        Color color = BoardCanvas.playerColor(piece.getColor());
        int ring = piece.ringAt(landing), index = piece.indexAt(landing);
        int own = 0;
        boolean opponentHere = false;
        for (Game.Player player : game.getPlayers())
            for (Piece other : player.getPieces())
                if (other.isOnCommonPath() && other.getRing() == ring && other.getBoardIndex() == index) {
                    if (other.getColor() == piece.getColor()) own++;
                    else opponentHere = true;
                }
        if (captured) canvas.say(piece, landing, "Captured! Back to the castle", color);
        else if (own >= 2) canvas.say(piece, landing, "Double Block formed!", color);
        else if (opponentHere && game.isSafeSquare(ring, index)) canvas.say(piece, landing, "Safe square: no capture", color);
    }

    /** The message over an opposing Double Block, at the route position {@code block} of {@code piece}. */
    private void sayBlock(Piece piece, int block, String text) {
        Color owner = BoardCanvas.playerColor(piece.getColor());
        int ring = piece.ringAt(block), index = piece.indexAt(block);
        for (Game.Player player : game.getPlayers()) {
            if (player.getColor() == piece.getColor()) continue;
            int count = 0;
            for (Piece other : player.getPieces())
                if (other.isOnCommonPath() && other.getRing() == ring && other.getBoardIndex() == index) count++;
            if (count >= 2) owner = BoardCanvas.playerColor(player.getColor());
        }
        canvas.say(piece, block, text, owner);
    }

    /** A click on one of the current player's pieces that cannot move: say why, where it happens. */
    private void explainStuckPiece(int index) {
        if (animating) return;
        Piece piece = game.getCurrentPlayer().getPieces().get(index);
        String reason = game.explainCannotMove(index);
        if (reason == null) return;
        int block = game.getBlockAhead(piece);
        if (block >= 0) sayBlock(piece, block, "Double Block: piece " + piece.getNumber() + " can't pass");
        if (block < 0 || reason.startsWith("Blocked ahead"))
            canvas.say(piece, piece.getProgress(), reason, BoardCanvas.playerColor(piece.getColor()));
        Sound.wrong();
    }

    /** After the dice move: capture sound, the surprise explanation and its walk, then questions. */
    private void afterMove(java.util.Map<Piece, Integer> atLanding) {
        if (captureSoundPending) Sound.capture();
        captureSoundPending = false;
        showSurpriseIfAny();
        animateChanges(atLanding, this::resolveSpecials);
    }

    /** Where every piece is now; compared later to walk what an action changed. */
    private java.util.Map<Piece, Integer> positions() {
        java.util.Map<Piece, Integer> map = new java.util.HashMap<>();
        for (Game.Player player : game.getPlayers())
            for (Piece piece : player.getPieces()) map.put(piece, piece.getProgress());
        return map;
    }

    /**
     * Walks, one after another, every piece that moved along the track since {@code before}
     * (forward or back). Pieces sent to their castle, or straight to Finish Home, just appear there.
     */
    private void animateChanges(java.util.Map<Piece, Integer> before, Runnable then) {
        java.util.List<Piece> moved = new java.util.ArrayList<>();
        for (java.util.Map.Entry<Piece, Integer> e : before.entrySet()) {
            int from = e.getValue(), to = e.getKey().getProgress();
            if (from != to && from >= 0 && to >= 0 && Math.abs(to - from) <= 40) moved.add(e.getKey());
        }
        walkAll(moved, 0, before, then);
    }

    private void walkAll(java.util.List<Piece> moved, int i, java.util.Map<Piece, Integer> before, Runnable then) {
        if (i >= moved.size()) { then.run(); return; }
        Piece piece = moved.get(i);
        walk(piece, before.get(piece), piece.getProgress(), () -> walkAll(moved, i + 1, before, then));
    }

    /**
     * Shows a piece hopping from one square to the next, from {@code from} to {@code to}
     * (about 0.1 s a square, a long move at most about 2 s), then runs {@code then}.
     */
    private void walk(Piece piece, int from, int to, Runnable then) {
        if (from < 0) from = to;                       // leaving the castle: one hop onto the start square
        int steps = Math.abs(to - from);
        animating = true;
        setControlsEnabled(false);
        canvas.startHop(piece, from);
        Sound.hop();
        Timer timer = new Timer(steps == 0 ? 160 : Math.max(45, Math.min(110, 2200 / steps)), null);
        final int target = to;
        timer.addActionListener(e -> {
            if (canvas.hopToward(target)) Sound.hop();
            else {
                timer.stop();
                canvas.endHop();
                animating = false;
                if (isShowing()) then.run();         // no question or surprise window after leaving the game
            }
        });
        timer.start();
    }

    /**
     * FR-28: tells the players what a surprise did. Called after every model action
     * (a move, an answer, a chosen opponent), because each can land on a surprise square.
     */
    private void showSurpriseIfAny() {
        Game.SurpriseEvent surprise = game.getLastSurprise();
        if (surprise == null) return;
        String text;
        switch (surprise) {
            case DIRECT_FINISH: text = "Your piece goes straight to FINISH HOME!"; break;
            case RETURN_CASTLE: text = "Your piece goes back to the castle."; break;
            case BACK_THREE: text = "Your piece moves back 3 squares (it stops before a Double Block)."; break;
            case SKIP_NEXT_TURN: text = game.getMessage().contains("extra turn after 6 cancelled")
                    ? "Your extra turn from the 6 is cancelled."
                    : "You lose your next turn."; break;
            case BONUS_ULTRABOOST: text = "Roll again right now with the Step die and the ULTRA die (1-6).\n"
                    + "Steps = Step x (ULTRA - 1). This roll does not count as a 6 in a row."; break;
            default: text = game.isAwaitingSurpriseTarget()
                    ? "Choose an opponent's piece: click one of the glowing pieces on the board.\n"
                      + "A die is rolled and that piece moves back half the result (rounded up)."
                    : "No opponent piece can move back, so this surprise is cancelled."; break;
        }
        Sound.surprise();
        if (actorIsBot) {                         // a bot does not wait for a click: the message stays in the panel
            notice = "SURPRISE for " + actorName + ": " + botSurpriseText(surprise);
            return;
        }
        GameDialogs.showSurprise(this, surprise, text);
    }

    /** The surprise in the third person, for the panel during a bot's turn (no "you"). */
    private String botSurpriseText(Game.SurpriseEvent surprise) {
        switch (surprise) {
            case DIRECT_FINISH: return "the piece goes straight to FINISH HOME!";
            case RETURN_CASTLE: return "the piece goes back to the castle.";
            case BACK_THREE: return "the piece moves back 3 squares (it stops before a Double Block).";
            case SKIP_NEXT_TURN: return game.getMessage().contains("extra turn after 6 cancelled")
                    ? "the extra turn from the 6 is cancelled." : actorName + " loses the next turn.";
            case BONUS_ULTRABOOST: return actorName + " rolls again right now with the Step die and the ULTRA die.";
            default: return game.isAwaitingSurpriseTarget()
                    ? "the bot picks an opponent's piece; a die is rolled and it moves back half the result (rounded up)."
                    : "no opponent piece can move back, so this surprise is cancelled.";
        }
    }

    /** The current player clicked an opponent piece for the "move an opponent back" surprise. */
    private void chooseSurpriseTarget(int playerIndex, int pieceIndex) {
        if (animating || !game.canSelectSurpriseTarget(playerIndex, pieceIndex)) return;
        java.util.Map<Piece, Integer> beforeChoice = positions();
        Game.Player owner = game.getPlayers().get(playerIndex);
        Piece target = owner.getPieces().get(pieceIndex);
        int before = target.getProgress();
        int die = controller.chooseSurpriseTarget(playerIndex, pieceIndex);
        int moved = before - target.getProgress();
        Sound.capture();
        String result = owner.getName() + "'s piece " + (pieceIndex + 1) + " moves back " + moved + " step(s)"
                + (moved < (die + 1) / 2 ? " (stopped by its start square or a Double Block)." : ".");
        if (actorIsBot) {
            notice = "SURPRISE: " + actorName + " rolled " + die + ". " + result;
            canvas.say(target, target.getProgress(), "Sent back " + moved + " step(s)", BoardCanvas.playerColor(owner.getColor()));
        } else GameDialogs.info(this, GameDialogs.SURPRISE, "DIE: " + die, result, null);
        showSurpriseIfAny();
        animateChanges(beforeChoice, this::resolveSpecials);
    }

    private void setControlsEnabled(boolean enabled) {
        updateHints();
        canvas.repaint();
    }

    /** Arrow while the current player is still learning the action, glow afterwards. */
    private boolean canSuggestMove() {
        if (animating || game.isGameOver() || controller.isBotTurn()
                || !game.isAwaitingPiece() || game.isAwaitingSurpriseTarget()
                || game.getPendingQuestion() != null) return false;
        int legalMoves = 0;
        for (int i = 0; i < game.getCurrentPlayer().getPieces().size(); i++) {
            if (game.canMove(i) && ++legalMoves >= 2) return true;
        }
        return false;
    }

    /** Displays a recommendation without changing the game state. */
    private void showSuggestedMove() {
        if (!canSuggestMove()) return;
        int index = controller.suggestMove();
        if (index < 0 || index >= game.getCurrentPlayer().getPieces().size()
                || !game.canMove(index)) {
            canvas.setSuggestedPiece(-1);
            suggestedMoveMessage = "No recommendation is available.";
        } else {
            Piece piece = game.getCurrentPlayer().getPieces().get(index);
            canvas.setSuggestedPiece(index);
            suggestedMoveMessage = "SMART MOVE ASSISTANT\n\nSuggested piece: "
                    + piece.getNumber() + "\n\n" + controller.explainSuggestedMove(index)
                    + "\n\nYou can still choose any legal piece.";
        }
        refreshPanel();
    }

    private void updateHints() {
        boolean suggestionReady = canSuggestMove();
        suggestMoveButton.setEnabled(suggestionReady);
        if (!suggestionReady) {
            suggestedMoveMessage = null;
            canvas.setSuggestedPiece(-1);
        }
        PlayerColor current = game.getCurrentPlayer().getColor();
        boolean rollReady = canRoll();
        dice.setReady(rollReady);
        extraDice.setReady(rollReady && extraDice.getParent().isVisible());
        dicePointer.setActive(rollReady && !rolledOnce.contains(current));
        dicePointer.setColor(BoardCanvas.playerColor(current));
        canvas.setPointAtPieces(game.isAwaitingSurpriseTarget() || movesMade.getOrDefault(current, 0) < POINTER_MOVES);
    }

    /**
     * Answers are given by the player who just moved, before the turn advances. After each answer
     * the result (and any surprise it led to) is explained, then the piece walks there; a landing on
     * another question square asks again.
     */
    private void resolveSpecials() {
        if (game.getPendingQuestion() == null || game.isAwaitingSurpriseTarget()) {
            refresh();       // while a surprise target is awaited, the board waits for a click
            return;
        }
        Question q = game.getPendingQuestion();
        int selection = actorIsBot ? controller.botChooseAnswer() : GameDialogs.askQuestion(this, q);
        if (selection < 0) { resolveSpecials(); return; }     // the window only closes through an answer
        java.util.Map<Piece, Integer> beforeAnswer = positions();
        Game.Player answering = game.getCurrentPlayer();
        boolean correct = controller.answer(selection);
        if (correct) Sound.correct(); else Sound.wrong();
        boolean capturedByAnswer = game.getMessage().contains("Captured");
        if (actorIsBot) notice = answering.getName() + " (bot) answered \"" + q.getText() + "\": " + game.getMessage();
        else GameDialogs.showAnswerResult(this, correct, game.getMessage());
        java.util.Map<Piece, Integer> afterAnswer = positions();
        showSurpriseIfAny();
        animateChanges(beforeAnswer, () -> {
            for (Piece p : answering.getPieces())     // where the answer took the piece
                if (beforeAnswer.get(p).intValue() != afterAnswer.get(p).intValue() && afterAnswer.get(p) >= 0) {
                    announceLanding(p, afterAnswer.get(p), capturedByAnswer);
                    if (actorIsBot) canvas.say(p, afterAnswer.get(p), correct ? "Bot: correct answer!" : "Bot: wrong answer",
                            BoardCanvas.playerColor(p.getColor()));
                }
            resolveSpecials();
        });
    }

    /**
     * Bonus: when it is a bot's turn, its next step runs after a short pause, so the players can follow it:
     * roll, choose a piece, choose an opponent for the "move back" surprise. Questions are answered in
     * {@link #resolveSpecials()}. Every decision comes from the controller (Bot in the model).
     */
    /** A longer wait before the next bot roll, so an important message can be read first. */
    private int botPause;

    private void scheduleBot(int delayMillis) {
        if (botScheduled || !controller.isBotTurn()) return;
        botScheduled = true;
        int wait = Math.max(delayMillis, botPause);
        botPause = 0;
        Timer timer = new Timer(wait, e -> { botScheduled = false; botStep(); });
        timer.setRepeats(false);
        timer.start();
    }

    private void botStep() {
        if (animating || !isShowing() || !controller.isBotTurn() || game.getPendingQuestion() != null) return;
        actorIsBot = true;
        actorName = game.getCurrentPlayer().getName();
        if (game.isAwaitingSurpriseTarget()) {
            int[] target = controller.botChooseSurpriseTarget();
            if (target != null) chooseSurpriseTarget(target[0], target[1]);
        } else if (game.isAwaitingPiece()) {
            int piece = controller.botChoosePiece();
            if (piece >= 0) moveAnimated(piece);
        } else if (canRoll()) {
            rollAnimated();
        }
    }

    /** Brings the whole screen up to date: the panel, and the final results once the game is over. */
    private void refresh() {
        refreshPanel();
        scheduleBot(700);
        if (game.isGameOver() && !resultShown) {
            resultShown = true;

            if (game.isTeamMode()) {
                // The HistoryRecorder observer already saved the match when it ended.
                String saveError = controller.getSaveError();
                if (saveError != null)
                    Theme.neonMessage(this, "History save failed",
                            "Could not save team match: " + saveError, Theme.RED);
                status.setText(game.getMessage());
                status.setForeground(GOLD);
                status.setFont(status.getFont().deriveFont(Font.BOLD, 24f));
                Sound.stopMusic();
                Sound.win();

                Timer teamResultsDelay = new Timer(2200, e -> {
                    if (isShowing()) {
                        JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(this);
                        frame.setContentPane(new TeamEndGameScreen(game, onBackToMenu, onRematch));
                        frame.revalidate();
                        frame.repaint();
                    }
                });
                teamResultsDelay.setRepeats(false);
                teamResultsDelay.start();
                return;
            }
            Game.Player winner = game.getFinishingOrder().get(0);
            status.setText(winner.getName().toUpperCase(java.util.Locale.ROOT) + " WINS!");
            status.setForeground(BoardCanvas.playerColor(winner.getColor()));
            status.setFont(status.getFont().deriveFont(Font.BOLD, 24f));

            Sound.stopMusic();
            Sound.win();

            Timer resultsDelay = new Timer(2200, e -> {
                if (isShowing()) {
                    showFinalResults();
                }
            });
            resultsDelay.setRepeats(false);
            resultsDelay.start();
        }
    }

    /** The turn, dice, steps and message panel, and the board hints, as the model has them now. */
    private void refreshPanel() {
        // Spell out the multiplier rule: steps = Step x (Boost - 1).
        int step = game.getStepDie();
        String extraName = difficulty.hasUltraBoostDie() || lastRollBonus ? "ULTRA" : "BOOST";
        String math;
        if (step == 0) math = "Click the dice to roll";
        else if (game.getExtraDie() == 0) math = step + " STEPS";
        else math = step + " × (" + extraName + " " + game.getExtraDie() + " − 1) = " + game.getSteps() + " STEPS";
        movementInfo.setText(math);
        movementInfo.setToolTipText(game.getExtraDie() == 0 ? null
                : "<html>Steps = Step die × (" + extraName + " die − 1)<br>"
                + extraName + " 1 → ×0 (no move), 2 → ×1, 3 → ×2"
                + (extraName.equals("ULTRA") ? ", 4 → ×3, 5 → ×4, 6 → ×5" : "")
                + "<br>A 6 on the Step die brings a piece out of the castle (the other die is not used).<br>"
                + "On the home path only the Step die counts.</html>");
        dice.setValue(step == 0 ? 1 : step);
        boolean hasExtra = game.getExtraDie() > 0
                || difficulty.hasBoostDie() || difficulty.hasUltraBoostDie();
        extraDice.getParent().setVisible(hasExtra);
        extraDice.setValue(game.getExtraDie() == 0 ? 1 : game.getExtraDie());
        extraCaption.setText(difficulty.hasUltraBoostDie() || lastRollBonus ? "ULTRA" : "BOOST");
        Game.Player current = game.getCurrentPlayer();
        Color playerColor = BoardCanvas.playerColor(current.getColor());

        playerTag.setText("●  " + current.getName().toUpperCase() + "'S TURN" + (current.isBot() ? "  (BOT)" : "")
                + (game.isTeamMode()
                        ? (game.getTeamOf(current.getColor()) == 0 ? "  [TEAM A]" : "  [TEAM B]")
                        : ""));
        playerTag.setOpaque(false);

        playerTag.setBackground(playerColor);
        playerTag.setForeground(Theme.TEXT);
        playerTag.setFont(Theme.semibold(18f));
        playerTag.setBorder(
            BorderFactory.createEmptyBorder(10, 18, 10, 18)
        );

        playerTag.revalidate();
        playerTag.repaint();
        boolean highlight = notice != null || game.isAwaitingPiece() || game.isAwaitingSurpriseTarget();
        boolean botTurn = current.isBot();
        if (!canSuggestMove()) suggestedMoveMessage = null;
        status.setText(suggestedMoveMessage != null ? suggestedMoveMessage
                : game.isAwaitingSurpriseTarget()
                ? (botTurn ? "Surprise: " + current.getName() + " (bot) is choosing an opponent's piece to move back."
                           : "Surprise: " + current.getName() + ", click a glowing opponent piece to move it back.")
                : notice != null ? notice
                : game.isAwaitingPiece()
                        ? (botTurn ? current.getName() + " (bot) is choosing a piece to move."
                                   : current.getName() + ": click a glowing piece on the board to move it.")
                : game.getMessage());
        status.setForeground(highlight ? GOLD : MUTED);
        status.setFont(new Font("SansSerif", highlight ? Font.BOLD : Font.PLAIN, highlight ? 16 : 13));
        status.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        status.revalidate();
        updateHints();
        canvas.repaint();
        trophyBanner.update(game.getAchievements().getUnlocks());
    }

    private void showFinalResults() {
        StringBuilder results = new StringBuilder("FINAL RANKINGS\n\n");
        int rank = 1;
        for (Game.Player player : game.getFinishingOrder())
            results.append(rank++).append(". ").append(player.getName()).append(" (")
                   .append(player.getColor()).append(")\n");
        long sec = game.getDurationSeconds();
        results.append("\nDifficulty: ").append(game.getDifficulty().getLabel());   // FR-31
        results.append("\nDuration: ").append(String.format("%02d:%02d:%02d", sec/3600, sec/60%60, sec%60));
        String saveError = controller.getSaveError();     // saved by the HistoryRecorder observer
        results.append(saveError == null ? "\n\nResult saved to the game history."
                                         : "\n\nUnable to save result: " + saveError);
        JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(this);
        frame.setContentPane(new EndGameScreen(results.toString(), onBackToMenu, onRematch,
                game.getAchievements().getUnlocks()));
        frame.revalidate();
        frame.repaint();    }

 
    
    private void showExitConfirmation() {
        JDialog dialog = new JDialog(
                SwingUtilities.getWindowAncestor(this),
                "Exit Game", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        final boolean[] exitConfirmed = {false};

        JPanel panel = new JPanel(new BorderLayout(0, 18)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.applyQuality(g2);

                g2.setPaint(new GradientPaint(
                        0, 0, new Color(37, 24, 54),
                        0, getHeight(), new Color(13, 18, 42)));
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(Theme.RED);
                g2.setStroke(new BasicStroke(1.7f));
                g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
                g2.dispose();
            }
        };
        panel.setBorder(BorderFactory.createEmptyBorder(24, 36, 24, 36));

        panel.add(
                Theme.neonHeading("EXIT CURRENT GAME?", Theme.RED, 22f),
                BorderLayout.NORTH);

        JLabel message = new JLabel(
                "<html>Your progress will be lost.<br>" +
                "This unfinished game will not be saved.</html>");
        message.setFont(Theme.ui(17f, Font.PLAIN));
        message.setForeground(Theme.TEXT);
        message.setPreferredSize(new Dimension(520, 76));
        panel.add(message, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        actions.setOpaque(false);

        NeonButton stay = new NeonButton(
                "Keep Playing", Theme.VIOLET,
                NeonButton.Glyph.PLAY, null);
        stay.setChevron(false);
        stay.setFocusable(false);
        stay.setPreferredSize(new Dimension(240, 72));
        stay.addActionListener(e -> dialog.dispose());

        NeonButton exit = new NeonButton(
                "Exit Game", Theme.RED,
                NeonButton.Glyph.BACK, null);
        exit.setChevron(false);
        exit.setFocusable(false);
        exit.setPreferredSize(new Dimension(220, 72));
        exit.addActionListener(e -> {
            exitConfirmed[0] = true;
            dialog.dispose();
        });

        actions.add(stay);
        actions.add(exit);
        panel.add(actions, BorderLayout.SOUTH);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ENTER"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        if (exitConfirmed[0]) {
            onBackToMenu.run();
        }
    }



    
}
