package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** U7.12: zwischen zwei Zielen pendeln erkennen. */
class SwingTest {
    private static Swing.Change change(String from, String to, double x, double seconds) {
        return new Swing.Change(from, to, x, -35, 112, seconds);
    }

    @Test
    void backAndForthInTheTrialChamber() {   // gemessen: Umkehr bei x 220,8 und 213,6
        assertTrue(Swing.swings(List.of(change("iron", "food", 220.8, 24), change("food", "iron", 213.6, 18),
                change("iron", "food", 220.7, 12))));
    }

    @Test
    void ordinaryWork() {
        assertFalse(Swing.swings(List.of()));
        assertFalse(Swing.swings(List.of(change("food", "iron", 0, 6), change("iron", "food", 7, 0))), "erst einmal");
        assertFalse(Swing.swings(List.of(change("iron", "food", 40, 24), change("food", "iron", 20, 18),
                change("iron", "food", 0, 12))), "er kommt voran");
        assertFalse(Swing.swings(List.of(change("iron", "smelt", 0, 90), change("smelt", "iron", 0, 50),
                change("iron", "smelt", 0, 30))), "abbauen und schmelzen im Wechsel");
        assertFalse(Swing.swings(List.of(change("coal", "food", 0, 9), change("iron", "coal", 0, 6),
                change("food", "iron", 0, 3))), "drei verschiedene Ziele");
    }
}
