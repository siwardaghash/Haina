package view;

import java.awt.*;
import java.util.EnumMap;
import javax.swing.*;

/** Local cosmetic settings: previews never roll the actual game dice. */
public final class DiceCustomizationScreen extends NeonScreen {
    private static final long serialVersionUID = 1L;
    private DiceStyle selected = DiceAppearance.getStyle();
    private final ButtonGroup group = new ButtonGroup();
    private final EnumMap<DiceStyle, JToggleButton> choices = new EnumMap<>(DiceStyle.class);
    private final DiceView preview = new DiceView();
    private final JLabel status = new JLabel(" ", SwingConstants.CENTER);
    private int face = 6;
    private final Timer animation = new Timer(90, e -> {
        face = face % 6 + 1;
        preview.showFace(face, Math.sin(face) * .25);
    });

    public DiceCustomizationScreen(Runnable onBack) {
        setLayout(new BorderLayout(16, 12));
        setBorder(BorderFactory.createEmptyBorder(22, 36, 22, 36));
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
        header.setOpaque(false);
        header.add(label("DICE CUSTOMIZATION", 30, Theme.TEXT));
        header.add(label("Choose your STEP dice style • BOOST and ULTRA stay unchanged", 14, Theme.MUTED));
        add(header, BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(2, 3, 12, 12));
        cards.setOpaque(false);
        for (DiceStyle style : DiceStyle.values()) {
            JPanel card = new JPanel(new BorderLayout(4, 4));
            card.setBackground(new Color(21, 24, 43));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(style.border, 1, true),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            DiceView sample = new DiceView();
            sample.setPreviewStyle(style);
            sample.setValue(6);
            card.add(sample, BorderLayout.CENTER);
            JToggleButton choice = new JToggleButton(style.toString());
            choice.setFont(new Font("SansSerif", Font.BOLD, 15));
            choice.setForeground(Theme.TEXT);
            choice.setBackground(new Color(43, 35, 67));
            choice.setFocusPainted(false);
            Theme.solidButton(choice);   // macOS ignores a plain button's colour and paints it white
            choice.addActionListener(e -> select(style));
            group.add(choice);
            choices.put(style, choice);
            card.add(choice, BorderLayout.SOUTH);
            cards.add(card);
        }
        add(cards, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(8, 4));
        bottom.setOpaque(false);
        JPanel previewRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        previewRow.setOpaque(false);
        previewRow.add(label("LIVE PREVIEW", 13, Theme.MUTED));
        previewRow.add(preview);
        JButton roll = button("Animate Preview", Theme.VIOLET, NeonButton.Glyph.DICE);
        roll.addActionListener(e -> {
            animation.restart();
            Timer stop = new Timer(650, event -> { animation.stop(); preview.setValue(face); });
            stop.setRepeats(false); stop.start();
        });
        previewRow.add(roll);
        bottom.add(previewRow, BorderLayout.NORTH);
        status.setForeground(Theme.TEXT);
        bottom.add(status, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.setOpaque(false);
        JButton back = button("Back", Theme.VIOLET, NeonButton.Glyph.BACK);
        back.addActionListener(e -> onBack.run());
        JButton reset = button("Reset to Default", Theme.VIOLET, NeonButton.Glyph.DICE);
        reset.addActionListener(e -> select(DiceStyle.CLASSIC));
        JButton apply = button("Apply Style", Theme.GREEN, NeonButton.Glyph.PLAY);
        apply.addActionListener(e -> status.setText(DiceAppearance.setStyle(selected)
                ? "Saved! Your next game will use " + selected + "."
                : "Applied for this session; saving preferences failed."));
        actions.add(back); actions.add(reset); actions.add(apply);
        bottom.add(actions, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
        select(selected);
    }

    private void select(DiceStyle style) {
        selected = style;
        for (DiceStyle option : choices.keySet()) {
            JToggleButton b = choices.get(option);
            b.setSelected(option == style);
            b.setText((option == style ? "✓ " : "") + option);
            b.setBackground(option == style ? new Color(78, 49, 118) : new Color(43, 35, 67));
        }
        preview.setPreviewStyle(style);
        preview.setValue(face);
        status.setText("Selected: " + style + " • Apply Style to save");
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    private static NeonButton button(String text, Color color, NeonButton.Glyph glyph) {
        NeonButton b = new NeonButton(text, color, glyph, null);
        b.setChevron(false);
        b.setPreferredSize(new Dimension(225, 54));
        return b;
    }

    @Override protected void onHidden() { animation.stop(); }
}
