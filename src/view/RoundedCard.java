package view;

import java.awt.*;
import javax.swing.*;

final class RoundedCard extends JPanel {
    private static final long serialVersionUID = 1L;
    private final Color color;
    private final int arc;
    RoundedCard(Color color, int arc) {
        this.color = color; this.arc = arc; setOpaque(false);
    }
    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fillRoundRect(4, 5, Math.max(0, getWidth()-8), Math.max(0, getHeight()-8), arc, arc);
        g2.setColor(color);
        g2.fillRoundRect(1, 1, Math.max(0, getWidth()-5), Math.max(0, getHeight()-7), arc, arc);
        g2.setColor(new Color(123, 158, 217, 72));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(1, 1, Math.max(0, getWidth()-6), Math.max(0, getHeight()-8), arc, arc);
        g2.dispose();
        super.paintComponent(g);
    }
}
