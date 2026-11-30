
package view;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;
import javax.swing.JComponent;
import model.QuestionPerformance;
import javax.swing.Timer;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

public final class LearningStatsPanel extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final Color GREEN = new Color(91, 220, 166);
    private static final Color RED = new Color(255, 112, 137);
    private static final Color GOLD = new Color(255, 199, 92);
    private static final Color LAVENDER = new Color(177, 151, 255);

    private String player;
    private QuestionPerformance performance =
            new QuestionPerformance(0, 0);
    
    private static final int ANIMATION_DURATION = 700;

    private long animationStartedAt;

    private final Timer animationTimer = new Timer(16, e -> {
        if (System.currentTimeMillis() - animationStartedAt >= ANIMATION_DURATION) {
            ((Timer) e.getSource()).stop();
        }
        repaint();
    });

	public enum StatCard {
	    CORRECT,
	    INCORRECT,
	    TOTAL_ANSWERS
	}
	
	private Consumer<StatCard> onCardClick;
	
	public void setOnCardClick(Consumer<StatCard> listener) {
	    this.onCardClick = listener;
	}

	public LearningStatsPanel() {
	    setOpaque(false);
	    setPreferredSize(new Dimension(866, 546));
	
	    addMouseListener(new MouseAdapter() {
	        @Override
	        public void mouseClicked(MouseEvent e) {
	            StatCard card = getCardAt(e.getX(), e.getY());
	
	            if (card != null && onCardClick != null) {
	                onCardClick.accept(card);
	            }
	        }
	
	        @Override
	        public void mouseExited(MouseEvent e) {
	            setCursor(Cursor.getDefaultCursor());
	        }
	    });
	
	    addMouseMotionListener(new MouseAdapter() {
	        @Override
	        public void mouseMoved(MouseEvent e) {
	            StatCard card = getCardAt(e.getX(), e.getY());
	
	            setCursor(card != null && onCardClick != null
	                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
	                    : Cursor.getDefaultCursor());
	        }
	    });
	}

    
    public void restartAccuracyAnimation() {
        animationStartedAt = System.currentTimeMillis();
        animationTimer.restart();
        repaint();
    }
    public void show(String player, QuestionPerformance performance) {
        this.player = player;
        this.performance = performance != null
                ? performance
                : new QuestionPerformance(0, 0);
        restartAccuracyAnimation();
        }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        Theme.applyQuality(g2);

        int w = getWidth();

        if (player == null) {
            drawCentered(g2, "SELECT A PLAYER", w, getHeight() / 2);
            g2.dispose();
            return;
        }

        // Player heading
        g2.setFont(Theme.display(24f));
        g2.setColor(Theme.TEXT);
        g2.drawString(player.toUpperCase(Locale.ROOT), 4, 34);

        g2.setFont(Theme.ui(13f, Font.PLAIN));
        g2.setColor(Theme.MUTED);
        g2.drawString("LIFETIME QUESTION PERFORMANCE", 5, 58);

        // Lifetime statistics
        int correct = performance.correctAnswers();
        int incorrect = performance.incorrectAnswers();
        int total = performance.totalAnswers();

        double accuracy = Math.max(0,
                Math.min(100, performance.accuracyPercentage()));
        
        float progress = Theme.easeOut(Theme.clamp01(
                (System.currentTimeMillis() - animationStartedAt)
                        / (float) ANIMATION_DURATION
        ));

        double animatedAccuracy = accuracy * progress;

        // Statistics cards
        int gap = 14;
        int margin = 4;
        int cardY = 100;
        int cardH = 145;
        int cardW = (w - 2 * margin - 2 * gap) / 3;
        
        drawStatCard(g2, margin, cardY, cardW, cardH,
                "CORRECT", String.valueOf(correct), GREEN);

        drawStatCard(g2, margin + cardW + gap, cardY,
                cardW, cardH, "INCORRECT",
                String.valueOf(incorrect), RED);

        drawStatCard(g2, margin + 2 * (cardW + gap), cardY,
                cardW, cardH, "TOTAL ANSWERS",
                String.valueOf(total), GOLD);


        // Accuracy section
        int sectionY = 300;

        g2.setFont(Theme.display(19f));
        g2.setColor(Theme.TEXT);
        g2.drawString("OVERALL ACCURACY", 5, sectionY);

        String percentage =
                String.format(Locale.ROOT, "%.1f%%", animatedAccuracy);

        g2.setFont(Theme.semibold(17f));
        g2.setColor(LAVENDER);
        g2.drawString(percentage,
                w - g2.getFontMetrics().stringWidth(percentage) - 5,
                sectionY);



        // Accuracy progress bar - same style as Trophy Cabinet
        int barY = sectionY + 22;
        int barH = 14;
        int barW = w - 8;

        // Dark rounded background
        g2.setColor(new Color(36, 32, 64));
        g2.fillRoundRect(4, barY, barW, barH, barH, barH);

        // Animated progress based on player accuracy
        int filled = Math.round(
                (float) (barW * animatedAccuracy / 100.0)
        );

        if (filled > 0) {

            // Same glowing effect as the Trophy Cabinet
            Theme.glow(
                    g2,
                    4 + filled,
                    barY + barH / 2f,
                    26,
                    TrophyArt.LEGENDARY,
                    70
            );

            // Same lavender-to-gold gradient
            g2.setPaint(new GradientPaint(
                    4, 0,
                    TrophyArt.COMMON,
                    4 + barW, 0,
                    TrophyArt.LEGENDARY
            ));

            // Rounded animated fill
            g2.fillRoundRect(
                    4,
                    barY,
                    Math.min(barW, Math.max(barH, filled)),
                    barH,
                    barH,
                    barH
            );
        }

        // Description
        g2.setFont(Theme.ui(13f, Font.PLAIN));
        g2.setColor(Theme.MUTED);

        String description = total == 0
                ? "No questions answered yet. Start playing to build your record!"
                : "Based on all recorded answers across completed games.";

        g2.drawString(description, 5, barY + 48);

        g2.dispose();
    }

	private StatCard getCardAt(int mouseX, int mouseY) {
	
	    if (player == null) {
	        return null;
	    }
	
	    int gap = 14;
	    int margin = 4;
	    int cardY = 100;
	    int cardH = 145;
	    int cardW = (getWidth() - 2 * margin - 2 * gap) / 3;
	
	    if (cardW <= 0) {
	        return null;
	    }
	
	    StatCard[] cards = StatCard.values();
	
	    for (int i = 0; i < cards.length; i++) {
	        int x = margin + i * (cardW + gap);
	
	        Rectangle bounds =
	                new Rectangle(x, cardY, cardW, cardH);
	
	        if (bounds.contains(mouseX, mouseY)) {
	            return cards[i];
	        }
	    }
	
	    return null;
	}

    private void drawStatCard(
            Graphics2D g2,
            int x, int y,
            int width, int height,
            String label,
            String value,
            Color accent) {

        RoundRectangle2D card = new RoundRectangle2D.Float(
                x, y, width, height, 20, 20
        );

        g2.setColor(new Color(20, 18, 40, 220));
        g2.fill(card);

        g2.setColor(Theme.alpha(accent, 130));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(card);

        Theme.glow(g2, x + width / 2f,
                y + height / 2f, 45, accent, 25);

        g2.setFont(Theme.semibold(12f));
        g2.setColor(Theme.MUTED);

        FontMetrics labelMetrics = g2.getFontMetrics();

        g2.drawString(label,
                x + (width - labelMetrics.stringWidth(label)) / 2,
                y + 43);

        g2.setFont(Theme.display(31f));
        g2.setColor(accent);

        FontMetrics valueMetrics = g2.getFontMetrics();

        g2.drawString(value,
                x + (width - valueMetrics.stringWidth(value)) / 2,
                y + 91);
    }

    private void drawCentered(
            Graphics2D g2, String text, int width, int y) {

        g2.setFont(Theme.display(22f));
        g2.setColor(Theme.MUTED);

        g2.drawString(text,
                (width - g2.getFontMetrics().stringWidth(text)) / 2,
                y);
    }
}
