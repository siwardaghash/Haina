package view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Board;
import model.Game;
import model.GameConfig;
import model.Piece;
import model.PlayerColor;

final class BoardCanvas extends JPanel {
    private static final long serialVersionUID = 1L;
    private final Board board;
    private final GameConfig config;
    private final Game game;
    private static final Color EMPTY = new Color(244, 247, 252);
    private static final Color OUTLINE = new Color(143, 162, 185);
    private static final int[][] PATH = makePath();

    private int hoveredPieceIndex = -1;
    private Piece suggestedPiece;
    private static final Color HINT_GOLD = new Color(255, 199, 92);

    void setSuggestedPiece(int index) {
        suggestedPiece = index >= 0 && index < game.getCurrentPlayer().getPieces().size()
                ? game.getCurrentPlayer().getPieces().get(index) : null;
        repaint();
    }

    private boolean hasSuggestedPiece() {
        return suggestedPiece != null && hopPiece == null && !game.isGameOver()
                && game.isAwaitingPiece() && !game.isAwaitingSurpriseTarget()
                && game.getPendingQuestion() == null && !game.getCurrentPlayer().isBot()
                && game.getCurrentPlayer().getPieces().contains(suggestedPiece)
                && game.canMove(suggestedPiece.getNumber() - 1);
    }
    
    private Piece hopPiece;
    private int hopProgress;
    private double pulse;
    /** Repaints only while a piece is waiting to be chosen, so the board is idle otherwise. */
    private final Timer pulseTimer;

    /** Pieces that can be clicked this frame: bounds and the piece index (0-3) of the current player. */
    private final List<Rectangle> hitBoxes = new ArrayList<>();
    private final List<Integer> hitIndexes = new ArrayList<>();
    private boolean pointAtPieces;
    private java.util.function.IntConsumer onPieceClicked = index -> { };
    /** The current player's pieces that cannot move with this roll; a click explains why. */
    private final List<Rectangle> stuckBoxes = new ArrayList<>();
    private final List<Integer> stuckIndexes = new ArrayList<>();
    private java.util.function.IntConsumer onStuckPieceClicked = index -> { };

    /** Bonus: a short message shown for a few seconds right above the square where something happened. */
    private static final class Bubble {
        final Piece piece; final int progress; final String text; final Color accent; final long born;
        Bubble(Piece piece, int progress, String text, Color accent) {
            this.piece = piece; this.progress = progress; this.text = text; this.accent = accent;
            born = System.currentTimeMillis();
        }
    }
    private static final long BUBBLE_MILLIS = 3200;
    private final List<Bubble> bubbles = new ArrayList<>();
    private final Timer bubbleTimer = new Timer(40, e -> {
        long now = System.currentTimeMillis();
        bubbles.removeIf(b -> now - b.born > BUBBLE_MILLIS);
        if (bubbles.isEmpty()) ((Timer) e.getSource()).stop();
        repaint();
    });

    BoardCanvas(Board board, GameConfig config, Game game) {
        this.game = game;
        this.board = board;
        this.config = config;
        // Created after game is set: Eclipse rejects a field initializer that reads game.
        pulseTimer = new Timer(90, e -> {
            if (hopPiece == null && (game.isAwaitingPiece() || game.isAwaitingSurpriseTarget())) { pulse += .35; repaint(); }
        });
        setOpaque(false);
        setPreferredSize(new Dimension(620, 520));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int index = pieceAt(e.getPoint());
                if (index >= 0) { onPieceClicked.accept(index); return; }
                for (int i = stuckBoxes.size() - 1; i >= 0; i--)
                    if (stuckBoxes.get(i).contains(e.getPoint())) { onStuckPieceClicked.accept(stuckIndexes.get(i)); return; }
            }
            @Override public void mousePressed(MouseEvent e) { hideHoverTip(); }
            @Override public void mouseExited(MouseEvent e) {
                hideHoverTip();
                if (hoveredPieceIndex != -1) {
                    hoveredPieceIndex = -1;
                    repaint();
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
        	@Override public void mouseMoved(MouseEvent e) {
        	    showHoverTip(e.getPoint());   // the note follows the square under the mouse
        	    int index = pieceAt(e.getPoint());

        	    int nextHovered = game.isAwaitingPiece() ? index : -1;

        	    if (hoveredPieceIndex != nextHovered) {
        	        hoveredPieceIndex = nextHovered;
        	        repaint();
        	    }

        	    setCursor(Cursor.getPredefinedCursor(index >= 0
        	            ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        	}
        });
    }

    // ------------------------------------------------------------ hover explanations (lecturer feedback)
    private int lastLeft, lastTop, lastCell;

    /** Bonus: hovering a special square explains what it does. */
    private Popup hoverPopup;
    private String hoverText;

    private void showHoverTip(Point mouse) {
        String text = isShowing() ? squareInfo(mouse) : null;
        if (text != null && text.equals(hoverText)) return;   // same square: keep the note as it is
        hideHoverTip();
        if (text == null) return;
        hoverText = text;
        JToolTip tip = createToolTip();
        tip.setTipText(text);
        Point at = new Point(mouse.x + 16, mouse.y + 18);
        SwingUtilities.convertPointToScreen(at, this);
        hoverPopup = PopupFactory.getSharedInstance().getPopup(this, tip, at.x, at.y);
        hoverPopup.show();
    }

    private void hideHoverTip() {
        hoverText = null;
        if (hoverPopup != null) { hoverPopup.hide(); hoverPopup = null; }
    }

    @Override public JToolTip createToolTip() {
        JToolTip tip = super.createToolTip();
        tip.setBackground(new Color(24, 22, 48));
        tip.setForeground(Color.WHITE);
        tip.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(160, 130, 245), 1),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        return tip;
    }

    private String squareInfo(Point p) {
        int cell = lastCell, left = lastLeft, top = lastTop;
        if (cell <= 0) return null;
        // the base track
        for (int i = 0; i < PATH.length; i++) {
            Rectangle r = new Rectangle(left + PATH[i][0] * cell, top + PATH[i][1] * cell, cell, cell);
            if (r.contains(p)) return SquareNotes.describe(board.getRings().get(0).get(i), 0, game);
        }
        // outer tracks (Medium, Hard)
        for (int ring = 1; ring < board.getRings().size(); ring++) {
            double inset = ring, side = 15 * cell + 2 * cell * inset;
            int n = board.getRings().get(ring).size();
            double step = side / (n / 4 + 1);
            for (int i = 0; i < n; i++) {
                double[] c = outerPoint(i, n, left - cell * inset, top - cell * inset, side);
                if (Math.abs(p.x - c[0]) <= step / 2 && Math.abs(p.y - c[1]) <= step / 2)
                    return SquareNotes.describe(board.getRings().get(ring).get(i), ring, game);
            }
        }
        // Castles, home paths and FINISH need no note: only special squares are explained.
        return null;
    }

    void setOnPieceClicked(java.util.function.IntConsumer listener) { onPieceClicked = listener; }
    void setOnStuckPieceClicked(java.util.function.IntConsumer listener) { onStuckPieceClicked = listener; }

    /** Shows {@code text} above the square of {@code piece} at route position {@code progress} (-1: its castle place). */
    void say(Piece piece, int progress, String text, Color accent) {
        bubbles.removeIf(b -> b.piece == piece && b.progress == progress);
        bubbles.add(new Bubble(piece, progress, text, accent));
        if (bubbles.size() > 3) bubbles.remove(0);
        bubbleTimer.start();
        repaint();
    }

    /** A current-player piece that cannot move: remember where it is, so a click on it can be explained. */
    private void addStuckBox(Game.Player player, Piece piece, int cx, int cy, int size) {
        if (hopPiece != null || !game.isAwaitingPiece() || player != game.getCurrentPlayer()
                || game.canMove(piece.getNumber() - 1) || piece.isFinished()) return;
        int h = size, w = (int) (size * .78), pad = Math.max(4, size / 5), baseY = cy + h / 2;
        stuckBoxes.add(new Rectangle(cx - w / 2 - pad, baseY - h - pad, w + 2 * pad, h + 2 * pad));
        stuckIndexes.add(piece.getNumber() - 1);
    }
    void setPointAtPieces(boolean point) { pointAtPieces = point; }

    /** The last drawn piece is on top, so search backwards. */
    private int pieceAt(Point p) {
        for (int i = hitBoxes.size() - 1; i >= 0; i--)
            if (hitBoxes.get(i).contains(p)) return hitIndexes.get(i);
        return -1;
    }

    @Override public void addNotify() { super.addNotify(); pulseTimer.start(); }
    @Override public void removeNotify() { pulseTimer.stop(); bubbleTimer.stop(); super.removeNotify(); }

    void startHop(Piece piece, int fromProgress) { hopPiece = piece; hopProgress = fromProgress; repaint(); }
    /** Moves one square towards the target (forward or back); returns false once it is there. */
    boolean hopToward(int target) {
        if (hopPiece == null || hopProgress == target) return false;
        hopProgress += target > hopProgress ? 1 : -1;
        repaint();   // the board is not redrawn on its own while nothing waits for a click
        return true;
    }
    void endHop() { hopPiece = null; repaint(); }

    /**
     * Click code for a piece, or -1: during a move it is the piece index (0-3) of the current
     * player; while the "move an opponent back" surprise waits, it is player * 4 + piece.
     */
    private int clickIndex(Game.Player player, Piece piece) {
        if (hopPiece != null || game.getCurrentPlayer().isBot()) return -1;
        if (game.isAwaitingSurpriseTarget()) {
            int p = game.getPlayers().indexOf(player);
            return game.canSelectSurpriseTarget(p, piece.getNumber() - 1) ? p * 4 + piece.getNumber() - 1 : -1;
        }
        return isMovable(player, piece) ? piece.getNumber() - 1 : -1;
    }

    private boolean isMovable(Game.Player player, Piece piece) {
        return hopPiece == null && game.isAwaitingPiece() && player == game.getCurrentPlayer()
                && game.canMove(piece.getNumber() - 1);
    }

    /**
     * Pin-shaped piece: shadow, pointed body, white head. A piece the current player can
     * move (clickIndex 0-3) glows, is clickable, and gets an arrow while the player is learning.
     */
    private void drawPin(Graphics2D g, int cx, int cy, int size, Color color, int clickIndex, double lift) {
        int h = size, w = (int) (size * .78);
        boolean glow = clickIndex >= 0;
        boolean recommended = glow && hasSuggestedPiece()
                && clickIndex == suggestedPiece.getNumber() - 1;
        if (glow) lift += Math.abs(Math.sin(pulse)) * size * .22; // movable pieces bob up and down
        int baseY = cy + h / 2 - (int) lift;
        if (glow) {
            int r = (int) (size * (.68 + .1 * Math.sin(pulse)));
            g.setColor(recommended ? new Color(255, 199, 92, 110) : new Color(255, 255, 255, 90));
            g.fillOval(cx - r, cy + h / 2 - r / 2, 2 * r, r);
            g.setColor(recommended ? HINT_GOLD : new Color(255, 255, 255, 230));
            g.setStroke(new BasicStroke(Math.max(2.5f, size / 7f)));
            g.drawOval(cx - r, cy + h / 2 - r / 2, 2 * r, r);
            int pad = Math.max(4, size / 5);
            hitBoxes.add(new Rectangle(cx - w / 2 - pad, baseY - h - pad, w + 2 * pad, h + 2 * pad));
            hitIndexes.add(clickIndex);
            if (pointAtPieces && !recommended) drawDownArrow(g, cx, (int) (baseY - h - size * .25 - Math.abs(Math.sin(pulse)) * size * .3), size, color);
        }
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(cx - w / 2, cy + h / 2 - h / 10, w, h / 5);
        drawCharacter(g, cx, baseY, (int) (size * .9), h, color);
        if (recommended) drawSuggestedBadge(g, cx, baseY - h, size);
    }

    /**
     * Bonus: each colour's pieces are a little character, so pieces are told apart by colour
     * and by shape: red robot, green frog, yellow chick, blue cat. Drawn in code (no image files).
     * The character stands on (cx, baseY) and is w wide and h tall.
     */
    private void drawCharacter(Graphics2D g, int cx, int baseY, int w, int h, Color color) {
        Graphics2D c = (Graphics2D) g.create();
        c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color dark = color.darker().darker();
        float line = Math.max(1.1f, h / 22f);
        double top = baseY - h;
        double eyeY;
        double eyeGap = w * .2, eye = Math.max(3, w * .26);
        if (color.equals(playerColor(PlayerColor.RED))) {                 // robot
            c.setColor(dark);
            c.setStroke(new BasicStroke(line));
            c.drawLine(cx, (int) (top + h * .02), cx, (int) (top + h * .16));
            c.fillOval((int) (cx - h * .05), (int) (top - h * .02), (int) (h * .1), (int) (h * .1));
            java.awt.geom.RoundRectangle2D head = new java.awt.geom.RoundRectangle2D.Double(cx - w * .4, top + h * .14, w * .8, h * .44, h * .14, h * .14);
            java.awt.geom.RoundRectangle2D body = new java.awt.geom.RoundRectangle2D.Double(cx - w * .32, top + h * .6, w * .64, h * .4, h * .1, h * .1);
            fillOutlined(c, body, color, dark, line);
            fillOutlined(c, head, color, dark, line);
            eyeY = top + h * .36;
            c.setColor(new Color(255, 255, 255, 200));
            c.fillRoundRect((int) (cx - w * .14), (int) (top + h * .72), (int) (w * .28), (int) (h * .12), 3, 3);
        } else if (color.equals(playerColor(PlayerColor.GREEN))) {        // frog
            java.awt.geom.Ellipse2D body = new java.awt.geom.Ellipse2D.Double(cx - w * .5, top + h * .3, w, h * .7);
            fillOutlined(c, new java.awt.geom.Ellipse2D.Double(cx - eyeGap - eye * .8, top + h * .12, eye * 1.6, eye * 1.6), color, dark, line);
            fillOutlined(c, new java.awt.geom.Ellipse2D.Double(cx + eyeGap - eye * .8, top + h * .12, eye * 1.6, eye * 1.6), color, dark, line);
            fillOutlined(c, body, color, dark, line);
            eyeY = top + h * .12 + eye * .8;
            c.setColor(dark);
            c.setStroke(new BasicStroke(line));
            c.drawArc((int) (cx - w * .22), (int) (top + h * .5), (int) (w * .44), (int) (h * .22), 200, 140);
        } else if (color.equals(playerColor(PlayerColor.YELLOW))) {       // chick
            c.setColor(dark);
            c.setStroke(new BasicStroke(line));
            c.drawArc((int) (cx - w * .06), (int) (top), (int) (w * .16), (int) (h * .2), 90, 180);
            c.drawArc((int) (cx - w * .02), (int) (top + h * .02), (int) (w * .16), (int) (h * .18), 90, 180);
            java.awt.geom.Ellipse2D body = new java.awt.geom.Ellipse2D.Double(cx - w * .45, top + h * .12, w * .9, h * .88);
            fillOutlined(c, body, color, dark, line);
            eyeY = top + h * .4;
            java.awt.geom.Path2D beak = new java.awt.geom.Path2D.Double();
            beak.moveTo(cx - w * .1, top + h * .52);
            beak.lineTo(cx + w * .1, top + h * .52);
            beak.lineTo(cx, top + h * .66);
            beak.closePath();
            c.setColor(new Color(245, 140, 40));
            c.fill(beak);
        } else {                                                          // cat
            java.awt.geom.Path2D ears = new java.awt.geom.Path2D.Double();
            ears.moveTo(cx - w * .42, top + h * .38);
            ears.lineTo(cx - w * .34, top + h * .02);
            ears.lineTo(cx - w * .08, top + h * .24);
            ears.closePath();
            ears.moveTo(cx + w * .42, top + h * .38);
            ears.lineTo(cx + w * .34, top + h * .02);
            ears.lineTo(cx + w * .08, top + h * .24);
            ears.closePath();
            fillOutlined(c, ears, color, dark, line);
            java.awt.geom.Ellipse2D body = new java.awt.geom.Ellipse2D.Double(cx - w * .45, top + h * .16, w * .9, h * .84);
            fillOutlined(c, body, color, dark, line);
            eyeY = top + h * .42;
            c.setColor(dark);
            c.setStroke(new BasicStroke(Math.max(1f, line * .8f)));
            for (int side = -1; side <= 1; side += 2) {
                c.drawLine((int) (cx + side * w * .12), (int) (top + h * .6), (int) (cx + side * w * .4), (int) (top + h * .56));
                c.drawLine((int) (cx + side * w * .12), (int) (top + h * .64), (int) (cx + side * w * .4), (int) (top + h * .66));
            }
            c.fillOval((int) (cx - w * .05), (int) (top + h * .55), (int) (w * .1), (int) (w * .07));
        }
        // eyes: white with a dark pupil, the same on every character
        for (int side = -1; side <= 1; side += 2) {
            double ex = cx + side * eyeGap;
            c.setColor(Color.WHITE);
            c.fill(new java.awt.geom.Ellipse2D.Double(ex - eye / 2, eyeY - eye / 2, eye, eye));
            c.setColor(new Color(25, 30, 45));
            double pupil = eye * .5;
            c.fill(new java.awt.geom.Ellipse2D.Double(ex - pupil / 2 + eye * .08, eyeY - pupil / 2, pupil, pupil));
        }
        c.dispose();
    }

    private static void fillOutlined(Graphics2D g, java.awt.Shape shape, Color fill, Color outline, float line) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(outline);
        g.setStroke(new BasicStroke(line));
        g.draw(shape);
    }

    /** Arrow whose tip is at (cx, tipY), pointing down at a piece. */
    private void drawDownArrow(Graphics2D g, int cx, int tipY, int size, Color color) {
        double s = Math.max(14, size * .7);
        java.awt.geom.Path2D arrow = new java.awt.geom.Path2D.Double();
        arrow.moveTo(cx, tipY);
        arrow.lineTo(cx - s * .5, tipY - s * .5);
        arrow.lineTo(cx - s * .2, tipY - s * .5);
        arrow.lineTo(cx - s * .2, tipY - s);
        arrow.lineTo(cx + s * .2, tipY - s);
        arrow.lineTo(cx + s * .2, tipY - s * .5);
        arrow.lineTo(cx + s * .5, tipY - s * .5);
        arrow.closePath();
        g.setColor(color);
        g.fill(arrow);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.draw(arrow);
    }

    /** A classic 52-square clockwise path on a 15 by 15 Ludo grid. */
    private static int[][] makePath() {
        List<int[]> p = new ArrayList<>();
        for (int x = 1; x <= 5; x++) p.add(new int[]{x, 6});
        for (int y = 5; y >= 0; y--) p.add(new int[]{6, y});
        p.add(new int[]{7, 0});
        for (int y = 0; y <= 5; y++) p.add(new int[]{8, y});
        for (int x = 9; x <= 14; x++) p.add(new int[]{x, 6});
        p.add(new int[]{14, 7});
        for (int x = 14; x >= 9; x--) p.add(new int[]{x, 8});
        for (int y = 9; y <= 14; y++) p.add(new int[]{8, y});
        p.add(new int[]{7, 14});
        for (int y = 14; y >= 9; y--) p.add(new int[]{6, y});
        for (int x = 5; x >= 0; x--) p.add(new int[]{x, 8});
        p.add(new int[]{0, 7});
        p.add(new int[]{0, 6});
        if (p.size() != 52) throw new IllegalStateException("Expected 52 squares, got " + p.size());
        return p.toArray(new int[0][]);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        hitBoxes.clear();
        hitIndexes.clear();
        stuckBoxes.clear();
        stuckIndexes.clear();
        int extra = board.getRings().size() - 1;

        int maxCell = extra == 0 ? 48 : 39;
        int gridSize = extra == 0 ? 15 : 19;

        int cell = Math.max(10, Math.min(maxCell,
                Math.min((getWidth() - 100) / gridSize,
                         (getHeight() - 25) / gridSize)));
        int size = 15 * cell;
        int left = (getWidth() - size) / 2;
        int top = (getHeight() - size) / 2;
        lastLeft = left; lastTop = top; lastCell = cell;      // for the hover explanations
        // Draw the actual outer tracks used by the movement model.
        if (extra >= 1) drawOuterTrack(g, board.getRings().get(1), left - cell * 1.0, top - cell * 1.0, size + 2.0 * cell, cell * .64);
        if (extra >= 2) drawOuterTrack(g, board.getRings().get(2), left - cell * 2.0, top - cell * 2.0, size + 4.0 * cell, cell * .56);

        // Home castles are always shown; pieces only for selected player colors.
        drawCastle(g, left, top, cell, 0, 0, PlayerColor.RED);
        drawCastle(g, left, top, cell, 9, 0, PlayerColor.GREEN);
        drawCastle(g, left, top, cell, 9, 9, PlayerColor.YELLOW);
        drawCastle(g, left, top, cell, 0, 9, PlayerColor.BLUE);

        // Central finish home.
        int c = left + 6 * cell, d = top + 6 * cell;
        g.setColor(new Color(32, 39, 65));
        g.fillRoundRect(c, d, 3 * cell, 3 * cell, 9, 9);
        drawHomePath(g, left, top, cell, PlayerColor.RED);
        drawHomePath(g, left, top, cell, PlayerColor.GREEN);
        drawHomePath(g, left, top, cell, PlayerColor.YELLOW);
        drawHomePath(g, left, top, cell, PlayerColor.BLUE);

        // The label goes on top of the home paths' last squares, on a dark pill so it stays readable.
        int finishSize = Math.max(10, cell / 3);
        g.setFont(new Font("SansSerif", Font.BOLD, finishSize));
        while (finishSize > 7 && g.getFontMetrics().stringWidth("FINISH") > 3 * cell - 10)
            g.setFont(new Font("SansSerif", Font.BOLD, --finishSize));
        FontMetrics fm = g.getFontMetrics();
        int pillW = fm.stringWidth("FINISH") + 10, pillH = fm.getHeight() + 2;
        g.setColor(new Color(32, 39, 65));
        g.fillRoundRect(c + 3 * cell / 2 - pillW / 2, d + 3 * cell / 2 - pillH / 2, pillW, pillH, pillH, pillH);
        g.setColor(Color.WHITE);
        g.drawString("FINISH", c + 3 * cell / 2 - fm.stringWidth("FINISH") / 2,
                d + 3 * cell / 2 + fm.getAscent() / 2 - 1);

        List<Board.Square> base = board.getRings().get(0);
        for (int i = 0; i < 52; i++) {
            int[] point = PATH[i];
            Board.Square square = base.get(i);
            drawCell(g, left + point[0] * cell, top + point[1] * cell,
                cell, squareColor(square), symbol(square));
            if (square.getType() == Board.SquareType.ARROW) {
                // Points along the arm toward the centre, i.e. into the home path.
                int dx = point[0] < 6 ? 1 : point[0] > 8 ? -1 : 0;
                int dy = point[1] < 6 ? 1 : point[1] > 8 ? -1 : 0;
                drawArrowGlyph(g, left + point[0] * cell + cell / 2, top + point[1] * cell + cell / 2, cell, dx, dy);
            }
        }
        drawPieces(g, left, top, cell);
        if (hasSuggestedPiece()) drawSuggestedDestination(g, left, top, cell);
        else drawHoverPreview(g, left, top, cell);
        drawBubbles(g, left, top, cell);
        g.dispose();
    }
    
    private void drawSuggestedBadge(Graphics2D g, int cx, int top, int size) {
        Graphics2D badge = (Graphics2D) g.create();
        badge.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, Math.min(12, size / 3))));
        FontMetrics fm = badge.getFontMetrics();
        String label = "BEST MOVE";
        int w = fm.stringWidth(label) + 12, h = fm.getHeight() + 4;
        int x = Math.max(2, Math.min(getWidth() - w - 2, cx - w / 2));
        int y = top - h - 4;
        if (y < 2) y = top + size + 4;
        badge.setColor(new Color(24, 20, 40));
        badge.fillRoundRect(x, y, w, h, 8, 8);
        badge.setColor(HINT_GOLD);
        badge.setStroke(new BasicStroke(1.5f));
        badge.drawRoundRect(x, y, w, h, 8, 8);
        badge.drawString(label, x + 6, y + 2 + fm.getAscent());
        badge.dispose();
    }

    private void drawSuggestedDestination(Graphics2D g, int left, int top, int cell) {
        if (!hasSuggestedPiece()) return;
        int landing = game.getPreviewLandingProgress(suggestedPiece.getNumber() - 1);
        if (landing < 0) return;
        double[] center = squareCenter(suggestedPiece, landing, left, top, cell);
        int x = (int) center[0], y = (int) center[1];
        int r = Math.max(5, cell / 2 - 2);
        if (landing >= suggestedPiece.getFinishProgress()) r = Math.max(5, cell / 4);
        Graphics2D hint = (Graphics2D) g.create();
        hint.setColor(new Color(255, 199, 92, 85));
        hint.fillRoundRect(x-r, y-r, 2*r, 2*r, 8, 8);
        hint.setColor(new Color(75, 45, 12));
        hint.setStroke(new BasicStroke(5f));
        hint.drawRoundRect(x-r, y-r, 2*r, 2*r, 8, 8);
        hint.setColor(HINT_GOLD);
        hint.setStroke(new BasicStroke(3f));
        hint.drawRoundRect(x-r, y-r, 2*r, 2*r, 8, 8);
        hint.dispose();
    }

    private void drawHoverPreview(Graphics2D g, int left, int top, int cell) {
        if (hoveredPieceIndex < 0 || !game.isAwaitingPiece()
                || hopPiece != null) {
            return;
        }

        int landing = game.getPreviewLandingProgress(hoveredPieceIndex);
        if (landing < 0) return;

        Piece piece = game.getCurrentPlayer().getPieces().get(hoveredPieceIndex);
        double[] center = squareCenter(piece, landing, left, top, cell);

        int x = (int) center[0];
        int y = (int) center[1];
        int radius = Math.max(10, cell / 2);

        Color color = playerColor(piece.getColor());

        Graphics2D preview = (Graphics2D) g.create();
        preview.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Transparent highlight over the destination.
        preview.setColor(new Color(
                color.getRed(), color.getGreen(), color.getBlue(), 90));
        preview.fillOval(x - radius, y - radius, radius * 2, radius * 2);

        // Bright outline.
        preview.setColor(Color.WHITE);
        preview.setStroke(new BasicStroke(5f));
        preview.drawOval(x - radius, y - radius, radius * 2, radius * 2);

        preview.setColor(color);
        preview.setStroke(new BasicStroke(3f));
        preview.drawOval(x - radius, y - radius, radius * 2, radius * 2);

        preview.dispose();
    }
    
    private void drawPieces(Graphics2D g, int left, int top, int cell) {
        // Pieces that share a square (any colour) are drawn smaller, side by side, so none hides another.
        java.util.Map<String, java.util.List<Piece>> sharing = new java.util.HashMap<>();
        for (Game.Player player : game.getPlayers())
            for (Piece piece : player.getPieces())
                if (piece != hopPiece && piece.getProgress() >= 0 && !piece.isFinished())
                    sharing.computeIfAbsent(squareKey(piece, piece.getProgress()), k -> new java.util.ArrayList<>()).add(piece);
        for (Game.Player player : game.getPlayers()) {
            for (Piece piece : player.getPieces()) {
                int progress = piece == hopPiece ? hopProgress : piece.getProgress();
                if (progress < 0) continue;
                int click = clickIndex(player, piece);
                double lift = piece == hopPiece ? cell * .35 : 0;
                Color color = playerColor(piece.getColor());
                if (progress >= piece.getFinishProgress()) {
                    double[] center = finishedPieceCenter(piece, left, top, cell);
                    drawPin(g, (int) center[0], (int) center[1],
                            Math.max(9, cell / 3), color, -1, 0);
                    continue;
                }
                double cx, cy;
                int size;
                int ring = piece.ringAt(progress);
                if (ring > 0) {
                    double inset = ring == 1 ? 1.0 : 2.0;
                    double side = 15 * cell + 2 * cell * inset;
                    double[] pos = outerPoint(piece.indexAt(progress), board.getRings().get(ring).size(),
                            left - cell * inset, top - cell * inset, side);
                    cx = pos[0]; cy = pos[1]; size = Math.max(12, cell * 2 / 3);
                } else {
                    int[] point = progress >= piece.getCommonLength()
                        ? homeCoordinates(piece.getColor(), progress - piece.getCommonLength())
                        : PATH[piece.indexAt(progress)];
                    cx = left + point[0] * cell + cell / 2.0;
                    cy = top + point[1] * cell + cell / 2.0;
                    size = Math.max(14, cell * 5 / 6);
                }
                java.util.List<Piece> here = piece == hopPiece ? null : sharing.get(squareKey(piece, progress));
                if (here != null && here.size() > 1) {
                    int slot = here.indexOf(piece), n = here.size();
                    double dx = n == 2 ? (slot == 0 ? -.22 : .22) : (slot % 2 == 0 ? -.22 : .22);
                    double dy = n == 2 ? 0 : (slot < 2 ? -.2 : .2);
                    cx += dx * cell;
                    cy += dy * cell;
                    size = Math.max(10, (int) (size * .62));
                }
                drawPin(g, (int) cx, (int) cy, size, color, click, lift);
                if (click < 0) addStuckBox(player, piece, (int) cx, (int) cy, size);
            }
        }
        drawDoubleBlocks(g, left, top, cell);
    }

    /** Identifies the square a piece stands on (track square, or a square of its home path). */
    private static String squareKey(Piece piece, int progress) {
        if (progress >= piece.getCommonLength()) return "home:" + piece.getColor() + ":" + (progress - piece.getCommonLength());
        return "track:" + piece.ringAt(progress) + ":" + piece.indexAt(progress);
    }

    /**
     * Two or more pieces of one player on a common-path square form a Double Block:
     * the square gets a frame in the player's colour and a badge with the number of pieces.
     */
    private void drawDoubleBlocks(Graphics2D g, int left, int top, int cell) {
        for (Game.Player player : game.getPlayers()) {
            java.util.Map<Integer, Integer> count = new java.util.HashMap<>();
            for (Piece piece : player.getPieces())
                if (piece != hopPiece && piece.isOnCommonPath())
                    count.merge(piece.getRing() * 1000 + piece.getBoardIndex(), 1, Integer::sum);
            for (java.util.Map.Entry<Integer, Integer> e : count.entrySet()) {
                if (e.getValue() < 2) continue;
                int ring = e.getKey() / 1000, index = e.getKey() % 1000;
                double cx, cy, size;
                if (ring == 0) {
                    cx = left + PATH[index][0] * cell + cell / 2.0;
                    cy = top + PATH[index][1] * cell + cell / 2.0;
                    size = cell;
                } else {
                    double inset = ring == 1 ? 1.0 : 2.0;
                    double side = 15 * cell + 2 * cell * inset;
                    int n = board.getRings().get(ring).size();
                    double[] pos = outerPoint(index, n, left - cell * inset, top - cell * inset, side);
                    cx = pos[0]; cy = pos[1]; size = side / (n / 4 + 1);
                }
                Color color = playerColor(player.getColor());
                g.setStroke(new BasicStroke(Math.max(2.5f, (float) size / 9f)));
                g.setColor(color.darker());
                g.drawRoundRect((int) (cx - size / 2), (int) (cy - size / 2), (int) size, (int) size, 8, 8);
                int badge = (int) Math.max(14, size * .45);
                int bx = (int) (cx + size / 2 - badge * .7), by = (int) (cy - size / 2 - badge * .3);
                g.setColor(Color.WHITE);
                g.fillOval(bx, by, badge, badge);
                g.setColor(color.darker());
                g.setStroke(new BasicStroke(2f));
                g.drawOval(bx, by, badge, badge);
                g.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, badge * 2 / 3)));
                drawCentered(g, "\u00d7" + e.getValue(), bx + badge / 2, by + badge * 3 / 4);
            }
        }
    }
    private static double[] finishedPieceCenter(Piece piece, int left, int top, int cell) {
        int lastHomeIndex = piece.getFinishProgress() - piece.getCommonLength();
        int[] tile = homeCoordinates(piece.getColor(), lastHomeIndex);
        int slot = piece.getNumber() - 1;

        double x = tile[0] + 0.28 + (slot % 2) * 0.44;
        double y = tile[1] + 0.28 + (slot / 2) * 0.44;
        return new double[] {left + x * cell, top + y * cell};
    }
    /** Centre of the square a piece stands on at {@code progress}; -1 is its place in the castle. */
    private double[] squareCenter(Piece piece, int progress, int left, int top, int cell) {
        if (progress < 0) {
            PlayerColor color = piece.getColor();
            int x = color == PlayerColor.GREEN || color == PlayerColor.YELLOW ? 9 : 0;
            int y = color == PlayerColor.YELLOW || color == PlayerColor.BLUE ? 9 : 0;
            int i = piece.getNumber() - 1;
            return new double[]{left + (x + (i % 2 == 0 ? 2 : 4)) * cell, top + (y + (i / 2 == 0 ? 2 : 4)) * cell};
        }
        if (progress >= piece.getFinishProgress()) {
            return finishedPieceCenter(piece, left, top, cell);
        }
        int ring = piece.ringAt(progress);
        if (ring > 0) {
            double inset = ring == 1 ? 1.0 : 2.0;
            return outerPoint(piece.indexAt(progress), board.getRings().get(ring).size(),
                    left - cell * inset, top - cell * inset, 15 * cell + 2 * cell * inset);
        }
        int[] point = progress >= piece.getCommonLength()
                ? homeCoordinates(piece.getColor(), progress - piece.getCommonLength())
                : PATH[piece.indexAt(progress)];
        return new double[]{left + point[0] * cell + cell / 2.0, top + point[1] * cell + cell / 2.0};
    }

    /** Each message is a white rounded box with a pointer down to its square; it pops in and fades out. */
    private void drawBubbles(Graphics2D g, int left, int top, int cell) {
        long now = System.currentTimeMillis();
        Font font = new Font("SansSerif", Font.BOLD, Math.max(11, Math.min(15, cell / 3)));
        List<Rectangle> placed = new ArrayList<>();   // later messages move aside instead of covering earlier ones
        for (Bubble b : bubbles) {
            long age = now - b.born;
            float alpha = age < 150 ? age / 150f : age > BUBBLE_MILLIS - 450 ? Math.max(0, (BUBBLE_MILLIS - age) / 450f) : 1f;
            double rise = age < 150 ? (1 - age / 150.0) * 8 : 0;
            double[] at = squareCenter(b.piece, b.progress, left, top, cell);
            Graphics2D c = (Graphics2D) g.create();
            c.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
            c.setFont(font);
            FontMetrics fm = c.getFontMetrics();
            int padX = 10, w = fm.stringWidth(b.text) + 2 * padX + 8, h = fm.getHeight() + 10, tip = 7;
            int tipX = (int) at[0], tipY = (int) (at[1] - cell * .42 + rise);
            int x = Math.max(4, Math.min(getWidth() - w - 4, tipX - w / 2));
            int y = tipY - tip - h;
            if (y < 4) {               // no room above (top row): show it below the square instead
                tipY = (int) (at[1] + cell * .42 - rise);
                y = tipY + tip;
            }
            boolean below = y > tipY;
            for (int tries = 0; tries < 6; tries++) {
                Rectangle box = new Rectangle(x, y, w, h);
                Rectangle hit = null;
                for (Rectangle r : placed) if (r.intersects(box)) hit = r;
                if (hit == null) break;
                y = below ? hit.y + hit.height + 4 : hit.y - h - 4;
                if (y < 4) { below = true; y = hit.y + hit.height + 4; }
            }
            placed.add(new Rectangle(x, y, w, h));
            java.awt.geom.Path2D pointer = new java.awt.geom.Path2D.Double();
            int px = Math.max(x + 10, Math.min(x + w - 10, tipX));
            int baseLine = below ? y + 1 : y + h - 1;
            int half = Math.abs(baseLine - tipY) > 2 * tip ? 3 : tip;   // moved aside: a narrow stem
            pointer.moveTo(px - half, baseLine);
            pointer.lineTo(px + half, baseLine);
            pointer.lineTo(px, tipY);
            pointer.closePath();
            c.setColor(new Color(0, 0, 0, 60));
            c.fillRoundRect(x + 2, y + 3, w, h, h, h);
            c.setColor(Color.WHITE);
            c.fillRoundRect(x, y, w, h, h, h);
            c.fill(pointer);
            c.setColor(b.accent);
            c.setStroke(new BasicStroke(2.2f));
            c.drawRoundRect(x, y, w, h, h, h);
            c.fillOval(x + padX - 2, y + h / 2 - 4, 8, 8);
            c.setColor(new Color(25, 30, 45));
            c.drawString(b.text, x + padX + 10, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            c.dispose();
        }
    }

    private void drawCastle(Graphics2D g, int left, int top, int cell, int x, int y, PlayerColor color) {
        int px = left + x * cell, py = top + y * cell;
        g.setColor(playerColor(color));
        g.fillRoundRect(px + 2, py + 2, 6 * cell - 4, 6 * cell - 4, 19, 19);
        g.setColor(new Color(255, 255, 255, 220));
        g.fillRoundRect(px + cell, py + cell, 4 * cell, 4 * cell, 16, 16);
        boolean active = false;
        for (GameConfig.PlayerSetup p : config.getPlayers()) {
            if (p.getColor() == color) active = true;
        }
        for (int i = 0; i < 4; i++) {
            if (active) {
                boolean inCastle = false;
                for (Game.Player player : game.getPlayers()) {
                    if (player.getColor() == color) inCastle = player.getPieces().get(i).isInCastle();
                }
                if (!inCastle) continue;
            }
            int tx = px + (i % 2 == 0 ? 2 : 4) * cell;
            int ty = py + (i / 2 == 0 ? 2 : 4) * cell;
            int radius = Math.max(5, cell / 2);
            g.setColor(new Color(0, 0, 0, 35));
            g.fillOval(tx - radius, ty - radius, radius * 2, radius * 2);
            if (!active) {
                g.setColor(new Color(180, 185, 195));
                g.fillOval(tx - radius, ty - radius, radius * 2, radius * 2);
                continue;
            }
            int click = -1;
            for (Game.Player player : game.getPlayers())
                if (player.getColor() == color && isMovable(player, player.getPieces().get(i))) click = i;
            drawPin(g, tx, ty - radius / 3, Math.max(14, cell * 5 / 6), playerColor(color), click, 0);
            if (click < 0)
                for (Game.Player player : game.getPlayers())
                    if (player.getColor() == color)
                        addStuckBox(player, player.getPieces().get(i), tx, ty - radius / 3, Math.max(14, cell * 5 / 6));
        }
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, cell / 3)));
        g.setColor(Color.WHITE);
        for (Game.Player player : game.getPlayers()) {
            if (player.getColor() == color) {
                drawCentered(g, player.getName().toUpperCase(),
                        px + 3 * cell, py + (int)(.7 * cell));
                break;
            }
        }
        }

    private void drawHomePath(Graphics2D g, int left, int top, int cell, PlayerColor color) {
        for (int i = 0; i < 6; i++) {
            int[] point = homeCoordinates(color, i);
            drawCell(g, left + point[0] * cell, top + point[1] * cell, cell, playerColor(color), "");
        }
    }

    private static int[] homeCoordinates(PlayerColor color, int index) {
        switch (color) {
            case RED: return new int[]{index + 1, 7};
            case GREEN: return new int[]{7, index + 1};
            case YELLOW: return new int[]{13 - index, 7};
            default: return new int[]{7, 13 - index};
        }
    }

    /** Ring indices are clockwise from the top-left corner. */
    private static double[] outerPoint(int index, int count, double x, double y, double size) {
        int perSide = count / 4;
        int side = index / perSide;
        int offset = index % perSide;
        // perSide + 1 cells per side: each corner square belongs to one side only, so no two
        // squares are drawn on top of each other (64 -> 17 x 17 cells, 72 -> 19 x 19 cells).
        double step = size / (perSide + 1);
        switch (side) {
            case 0: return new double[]{x + (offset + .5) * step, y + step / 2};
            case 1: return new double[]{x + size - step / 2, y + (offset + .5) * step};
            case 2: return new double[]{x + size - (offset + .5) * step, y + size - step / 2};
            default: return new double[]{x + step / 2, y + size - (offset + .5) * step};
        }
    }

    private void drawOuterTrack(Graphics2D g, List<Board.Square> ring,
                                double x, double y, double size, double unusedDiameter) {
        int n = ring.size();
        int cellSize = Math.max(6, (int)Math.round(size / (n / 4 + 1)) - 2);
        for (int i = 0; i < n; i++) {
            double[] point = outerPoint(i, n, x, y, size);
            Board.Square square = ring.get(i);
            int cx = (int)Math.round(point[0]), cy = (int)Math.round(point[1]);
            g.setColor(squareColor(square));
            g.fillRoundRect(cx - cellSize/2, cy - cellSize/2, cellSize, cellSize, 4, 4);
            g.setColor(OUTLINE);
            g.drawRoundRect(cx - cellSize/2, cy - cellSize/2, cellSize, cellSize, 4, 4);
            if (square.getType() == Board.SquareType.ARROW) {
                // Points from its side of the outer track toward the next inner track.
                int side = i / (n / 4);
                int[][] inward = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
                drawArrowGlyph(g, cx, cy, cellSize, inward[side][0], inward[side][1]);
            }
            String label = symbol(square);
            if (!label.isEmpty()) {
                g.setFont(new Font("SansSerif", Font.BOLD, Math.max(8, cellSize / 2)));
                g.setColor(new Color(18, 28, 48));
                drawCentered(g, label, cx, cy + cellSize/5);
            }
        }
    }

    /** A dark arrow centred on (cx, cy), pointing in direction (dx, dy). */
    private void drawArrowGlyph(Graphics2D g, int cx, int cy, int cell, int dx, int dy) {
        double s = cell * .32;
        java.awt.geom.Path2D arrow = new java.awt.geom.Path2D.Double();
        arrow.moveTo(s, 0);
        arrow.lineTo(0, -s * .8);
        arrow.lineTo(0, -s * .3);
        arrow.lineTo(-s, -s * .3);
        arrow.lineTo(-s, s * .3);
        arrow.lineTo(0, s * .3);
        arrow.lineTo(0, s * .8);
        arrow.closePath();
        Graphics2D a = (Graphics2D) g.create();
        a.translate(cx, cy);
        a.rotate(Math.atan2(dy, dx));
        a.setColor(new Color(24, 32, 51));
        a.fill(arrow);
        a.dispose();
    }

    private void drawCell(Graphics2D g, int x, int y, int cell, Color color, String symbol) {
        g.setColor(color);
        g.fillRoundRect(x + 1, y + 1, cell - 2, cell - 2, 5, 5);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(x + 1, y + 1, cell - 2, cell - 2, 5, 5);
        if (!symbol.isEmpty()) {
            g.setColor(new Color(24, 32, 51));
            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, cell / 2)));
            drawCentered(g, symbol, x + cell / 2, y + cell / 2 + cell / 6);
        }
    }
    private void drawCentered(Graphics2D g, String value, int x, int y) {
        g.drawString(value, x - g.getFontMetrics().stringWidth(value) / 2, y);
    }
    private Color squareColor(Board.Square s) {
        switch (s.getType()) {
            case START: case ARROW: return playerColor(s.getOwner());
            case PROTECTION: return new Color(196, 174, 252);
            case QUESTION_EASY: return new Color(184, 240, 204);
            case QUESTION_MEDIUM: return new Color(255, 230, 161);
            case QUESTION_HARD: return new Color(248, 175, 192);
            case SURPRISE: return new Color(227, 136, 198);
            default: return EMPTY;
        }
    }
    private String symbol(Board.Square s) {
        switch (s.getType()) {
            case START: return "#";
            case ARROW: return ""; // drawn by drawArrowGlyph, pointing the right way
            case PROTECTION: return "★";
            case QUESTION_EASY: case QUESTION_MEDIUM: case QUESTION_HARD: return "?";
            case SURPRISE: return "!";
            default: return "";
        }
    }
    static Color playerColor(PlayerColor color) {
        if (color == null) return EMPTY;
        switch (color) {
            case RED: return new Color(241, 91, 105);
            case GREEN: return new Color(83, 204, 146);
            case YELLOW: return new Color(245, 205, 79);
            default: return new Color(94, 159, 240);
        }
    }
}
