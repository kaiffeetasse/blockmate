package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E10.5: im Drachenatem das Fluchtziel setzen duerfen. */
class BreathTest {
    @Test
    @DisplayName("E10.5 fremdes Baritone-Ziel wegwerfen, eigenes behalten")
    void foreignGoal() {
        assertTrue(Breath.foreignGoal(true, false), "aktiver Prozess mit einem Ziel, das nicht unseres ist (Run 23)");
        assertFalse(Breath.foreignGoal(true, true), "unser eigenes Ziel bleibt");
        assertFalse(Breath.foreignGoal(false, false), "nichts aktiv: nichts wegzuwerfen");
    }

    @Test
    @DisplayName("E10.5 Fluchtziel neu rechnen: erreicht oder wieder im Atem (hoechstens jede Sekunde)")
    void refreshGoal() {
        assertTrue(Breath.refreshGoal(true, false, 0), "Ziel erreicht: neues Ziel");
        assertFalse(Breath.refreshGoal(false, true, 300), "noch keine Sekunde her");
        assertTrue(Breath.refreshGoal(false, true, Breath.UPDATE_MS), "wieder im Atem, eine Sekunde her");
        assertFalse(Breath.refreshGoal(false, false, 60_000), "draussen: nichts neu rechnen");
    }
}
