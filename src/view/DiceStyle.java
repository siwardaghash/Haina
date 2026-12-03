package view;

import java.awt.Color;

/** Visual styles only; no dice or movement rules are changed. */
enum DiceStyle {
    CLASSIC("Classic", 0xFAFBFF, 0x202D4B, 0xD2DCF0),
    NEON("Neon", 0x201236, 0xE0A5FF, 0xAC62FF),
    ROYAL_GOLD("Royal Gold", 0x382915, 0xFFDA79, 0xEAC05E),
    GALAXY("Galaxy", 0x25204F, 0xB7DDFF, 0x887BFC),
    EMERALD("Emerald", 0x103D33, 0x8EFFCB, 0x37D4A1),
    ROSE("Rose", 0x51243E, 0xFFC5E0, 0xF18AB9);

    final Color body, pips, border;
    private final String label;

    DiceStyle(String label, int body, int pips, int border) {
        this.label = label;
        this.body = new Color(body);
        this.pips = new Color(pips);
        this.border = new Color(border);
    }

    @Override public String toString() { return label; }
}
