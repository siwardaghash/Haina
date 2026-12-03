package view;

import java.awt.*;
import javax.swing.*;

final class DiceView extends JComponent {
    private static final long serialVersionUID = 1L;

    private int value = 1;
    private double angle;
    private Color tint = new Color(250, 251, 255);
    private boolean fixedTint;
    private DiceStyle previewStyle;
    private boolean ready;
    double pulse;

    DiceView() {
        setPreferredSize(new Dimension(72, 72));
    }

    /** A die that can be clicked to roll glows and shows a hand cursor. */
    void setReady(boolean ready) {
        this.ready = ready;
        setCursor(Cursor.getPredefinedCursor(ready ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        setToolTipText(ready ? "Click to roll" : null);
        repaint();
    }

    void setValue(int value) {
        this.value = Math.max(1, Math.min(6, value));
        this.angle = 0;
        repaint();
    }

    /** A face shown while rolling, slightly turned. */
    void showFace(int value, double angle) {
        this.value = Math.max(1, Math.min(6, value));
        this.angle = angle;
        repaint();
    }

    void setPreviewStyle(DiceStyle style) {
        this.previewStyle = style;
        repaint();
    }

    void setTint(Color tint) {
        this.tint = tint;
        this.fixedTint = true;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
            RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON
        );

        DiceStyle style = previewStyle != null ? previewStyle : DiceAppearance.getStyle();
        boolean custom = !fixedTint && style != DiceStyle.CLASSIC;
        int size = Math.min(getWidth(), getHeight()) - 14;
        if (size <= 0) { g2.dispose(); return; }
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;
        if (ready) {
            int alpha = (int) (130 + 90 * Math.sin(pulse));
            g2.setColor(new Color(255, 255, 255, Math.max(30, Math.min(230, alpha))));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(x - 4, y - 4, size + 8, size + 8, 22, 22);
        }
        g2.rotate(angle, getWidth() / 2.0, getHeight() / 2.0);

        // Soft shadow
        g2.setColor(new Color(0, 0, 0, 55));
        g2.fillRoundRect(x + 3, y + 4, size, size, 18, 18);

        // Dice body
        g2.setColor(custom ? style.body : tint);
        g2.fillRoundRect(x, y, size, size, 18, 18);

        // Subtle border
        g2.setColor(custom ? style.border : new Color(210, 220, 240));
        g2.drawRoundRect(x, y, size, size, 18, 18);

        // Dice dots
        g2.setColor(custom ? style.pips : new Color(32, 45, 75));

        int left = x + size / 4;
        int center = x + size / 2;
        int right = x + size * 3 / 4;

        int top = y + size / 4;
        int middle = y + size / 2;
        int bottom = y + size * 3 / 4;

        int dotSize = Math.max(7, size / 8);

        if (value == 1 || value == 3 || value == 5) {
            drawDot(g2, center, middle, dotSize);
        }

        if (value >= 2) {
            drawDot(g2, left, top, dotSize);
            drawDot(g2, right, bottom, dotSize);
        }

        if (value >= 4) {
            drawDot(g2, right, top, dotSize);
            drawDot(g2, left, bottom, dotSize);
        }

        if (value == 6) {
            drawDot(g2, left, middle, dotSize);
            drawDot(g2, right, middle, dotSize);
        }

        g2.dispose();
    }

    private void drawDot(Graphics2D g, int x, int y, int size) {
        g.fillOval(x - size / 2, y - size / 2, size, size);
    }
}
