
package view;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.QuestionAnswerDetail;
import model.QuestionAnswerDetailStore.SavedAnswer;

final class QuestionHistoryDialog {

    private static final Color GREEN = new Color(91, 220, 166);
    private static final Color RED = new Color(255, 112, 137);
    private static final Color GOLD = new Color(255, 199, 92);

    private QuestionHistoryDialog() {}

    static void show(
            Component parent,
            String playerName,
            LearningStatsPanel.StatCard filter,
            List<SavedAnswer> answers) {

        List<SavedAnswer> filtered = new ArrayList<>();

        for (SavedAnswer answer : answers) {
            boolean correct = answer.detail().correct();

            if (filter == LearningStatsPanel.StatCard.CORRECT && !correct)
                continue;

            if (filter == LearningStatsPanel.StatCard.INCORRECT && correct)
                continue;

            filtered.add(answer);
        }

        Color accent = switch (filter) {
            case CORRECT -> GREEN;
            case INCORRECT -> RED;
            case TOTAL_ANSWERS -> GOLD;
        };

        String title = switch (filter) {
            case CORRECT -> "CORRECT ANSWERS";
            case INCORRECT -> "INCORRECT ANSWERS";
            case TOTAL_ANSWERS -> "ALL ANSWERS";
        };

        JDialog dialog = new JDialog(
                SwingUtilities.getWindowAncestor(parent),
                "Question History",
                Dialog.ModalityType.APPLICATION_MODAL);

        dialog.setUndecorated(true);
        Theme.transparentCorners(dialog);

        JPanel root = new JPanel(new BorderLayout(0, 18)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.applyQuality(g2);

                int w = getWidth();
                int h = getHeight();

                RoundRectangle2D shape =
                        new RoundRectangle2D.Float(
                                1, 1, w - 3, h - 3, 30, 30);

                g2.setPaint(new GradientPaint(
                        0, 0, new Color(30, 22, 58),
                        0, h, new Color(12, 14, 34)));

                g2.fill(shape);
                g2.setColor(Theme.alpha(accent, 160));
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(shape);
                g2.dispose();
            }
        };

        root.setOpaque(false);
        root.setBorder(
                BorderFactory.createEmptyBorder(25, 30, 22, 30));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        header.add(
                Theme.neonHeading(title, accent, 27f),
                BorderLayout.NORTH);

        JLabel subtitle = new JLabel(
                playerName + "  |  " + filtered.size()
                        + " SAVED ANSWERS");

        subtitle.setFont(Theme.semibold(13f));
        subtitle.setForeground(Theme.MUTED);
        header.add(subtitle, BorderLayout.SOUTH);

        root.add(header, BorderLayout.NORTH);

        JPanel entries = new JPanel();
        entries.setOpaque(false);
        entries.setLayout(new BoxLayout(entries, BoxLayout.Y_AXIS));

        if (filtered.isEmpty()) {
            JLabel empty = new JLabel(
                    "<html>No saved question details for this category."
                    + "<p>Older games may have totals without"
                    + " individual question records.</p></html>");

            empty.setFont(Theme.ui(15f, Font.PLAIN));
            empty.setForeground(Theme.MUTED);
            entries.add(empty);
        } else {
            for (SavedAnswer saved : filtered) {
                entries.add(createAnswerCard(saved));
                entries.add(Box.createVerticalStrut(12));
            }
        }

        JScrollPane scroll = new JScrollPane(entries);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        Theme.neonScrollBar(scroll, accent);
        root.add(scroll, BorderLayout.CENTER);

        NeonButton close = new NeonButton(
                "CLOSE", accent, NeonButton.Glyph.BACK, null);

        close.setChevron(false);
        close.setFocusable(false);
        close.setPreferredSize(new Dimension(180, 55));
        close.addActionListener(e -> dialog.dispose());

        JPanel bottom = new JPanel(
                new FlowLayout(FlowLayout.CENTER));
        bottom.setOpaque(false);
        bottom.add(close);

        root.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setSize(840, 650);
        dialog.setLocationRelativeTo(parent);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setVisible(true);
    }

    private static JPanel createAnswerCard(SavedAnswer saved) {

        QuestionAnswerDetail detail = saved.detail();

        Color accent = detail.correct() ? GREEN : RED;

        JPanel card = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.applyQuality(g2);

                g2.setColor(new Color(20, 18, 40));
                g2.fillRoundRect(
                        0, 0, getWidth() - 1,
                        getHeight() - 1, 20, 20);

                g2.setColor(Theme.alpha(accent, 130));
                g2.setStroke(new BasicStroke(1.3f));
                g2.drawRoundRect(
                        0, 0, getWidth() - 1,
                        getHeight() - 1, 20, 20);

                g2.dispose();
            }
        };

        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(
                BorderFactory.createEmptyBorder(16, 20, 16, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        String status = detail.correct() ? "CORRECT" : "INCORRECT";

        JLabel metadata = new JLabel(
                "GAME #" + saved.gameId()
                        + "   |   "
                        + detail.difficulty().toUpperCase()
                        + "   |   " + status);

        metadata.setFont(Theme.semibold(12f));
        metadata.setForeground(accent);
        metadata.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(metadata);
        card.add(Box.createVerticalStrut(13));

        JLabel question = wrappedLabel(
                detail.questionText(), Theme.TEXT);

        card.add(question);
        card.add(Box.createVerticalStrut(12));

        JLabel selected = wrappedLabel(
                "YOUR ANSWER: " + detail.selectedAnswer(),
                detail.correct() ? GREEN : RED);

        card.add(selected);

        if (!detail.correct()) {

            card.add(Box.createVerticalStrut(10));

            JLabel correctAnswer = wrappedLabel(
                    "CORRECT ANSWER: " + detail.correctAnswer(),
                    GREEN);

            correctAnswer.setVisible(false);

            JButton reveal = new JButton("SHOW CORRECT ANSWER");
            reveal.setFont(Theme.semibold(12f));
            reveal.setForeground(GREEN);
            reveal.setBackground(new Color(34, 29, 60));
            reveal.setFocusPainted(false);
            reveal.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            reveal.setAlignmentX(Component.LEFT_ALIGNMENT);

            reveal.addActionListener(e -> {
                boolean visible = !correctAnswer.isVisible();

                correctAnswer.setVisible(visible);
                reveal.setText(visible
                        ? "HIDE CORRECT ANSWER"
                        : "SHOW CORRECT ANSWER");

                card.setMaximumSize(new Dimension(
                        Integer.MAX_VALUE,
                        card.getPreferredSize().height));

                card.revalidate();
                card.repaint();
            });

            card.add(reveal);
            card.add(Box.createVerticalStrut(8));
            card.add(correctAnswer);
        }

        card.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                card.getPreferredSize().height));

        return card;
    }

    private static JLabel wrappedLabel(
            String value, Color color) {

        String safe = value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");

        JLabel label = new JLabel(
                "<html><div style='width:630px'>"
                        + safe + "</div></html>");

        label.setFont(Theme.ui(14f, Font.PLAIN));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        return label;
    }
}
