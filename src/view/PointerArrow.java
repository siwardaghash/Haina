package view;

import java.awt.*;
import javax.swing.*;

/** A bouncing arrow that points right, at the dice, until the player has rolled once. */
final class PointerArrow extends JComponent {
    private static final long serialVersionUID = 1L;
    private boolean active;
    private Color color = new Color(255, 199, 92);   // gold until the first player colour is set
    double bounce;

    PointerArrow() { setPreferredSize(new Dimension(44, 66)); }

    void setActive(boolean active) { this.active = active; repaint(); }
    void setColor(Color color) { this.color = color; repaint(); }

    @Override protected void paintComponent(Graphics g) {
        if (!active) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int shift = (int) (6 * Math.sin(bounce));
        int midY = getHeight() / 2 - 6, tip = getWidth() - 4 + shift;
        java.awt.geom.Path2D arrow = new java.awt.geom.Path2D.Double();
        arrow.moveTo(tip, midY);
        arrow.lineTo(tip - 16, midY - 14);
        arrow.lineTo(tip - 16, midY - 6);
        arrow.lineTo(tip - 34, midY - 6);
        arrow.lineTo(tip - 34, midY + 6);
        arrow.lineTo(tip - 16, midY + 6);
        arrow.lineTo(tip - 16, midY + 14);
        arrow.closePath();
        g2.setColor(color);
        g2.fill(arrow);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2f));
        g2.draw(arrow);
        g2.dispose();
    }
}
