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

    @Test
    @DisplayName("E10.7 auf der Flucht nicht durch Obsidian graben, durch Pflasterstein und Endstein schon")
    void diggable() {
        assertFalse(Breath.diggable(50), "Obsidian: 9 s je Block (run-38, Fuss des Kristallturms)");
        assertTrue(Breath.diggable(2), "Pflasterstein, seine eigene Saeule");
        assertTrue(Breath.diggable(3), "Endstein");
    }

    @Test
    @DisplayName("E10.7 im Atem nicht vom Fleck gekommen: Weg wegwerfen und von hier neu planen")
    void stalled() {
        assertTrue(Breath.stalled(true, 0.2), "eine Sekunde im Atem und kaum bewegt");
        assertFalse(Breath.stalled(true, 1.5), "er kommt voran");
        assertFalse(Breath.stalled(false, 0), "draussen steht er zu Recht");
    }
}
