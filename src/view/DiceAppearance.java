package view;

import java.util.Objects;
import java.util.prefs.Preferences;

/** Local visual preference shared across game screens. */
final class DiceAppearance {
    private static final String KEY = "diceStyle";
    private static DiceStyle style = load();

    private DiceAppearance() { }

    private static DiceStyle load() {
        try {
            return DiceStyle.valueOf(Preferences.userNodeForPackage(DiceAppearance.class)
                    .get(KEY, DiceStyle.CLASSIC.name()));
        } catch (IllegalArgumentException | SecurityException | IllegalStateException e) {
            return DiceStyle.CLASSIC;
        }
    }

    static DiceStyle getStyle() { return style; }

    /** Returns false if the setting could not be persisted. */
    static boolean setStyle(DiceStyle selected) {
        style = Objects.requireNonNull(selected);
        try {
            Preferences prefs = Preferences.userNodeForPackage(DiceAppearance.class);
            prefs.put(KEY, style.name());
            prefs.flush();
            return true;
        } catch (java.util.prefs.BackingStoreException | SecurityException | IllegalStateException e) {
            return false;
        }
    }
}
