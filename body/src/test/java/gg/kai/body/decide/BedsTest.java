package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E8.5: Betten sind optional, ohne Fortschritt weiterziehen. */
class BedsTest {
    @Test
    @DisplayName("E8.5 Betten-Plan: drei Minuten ohne Fortschritt, dann ohne Betten weiter")
    void giveUp() {
        assertFalse(Beds.giveUp(true, 0), "gerade angefangen");
        assertFalse(Beds.giveUp(true, Beds.GIVE_UP_MS - 1), "noch keine drei Minuten");
        assertTrue(Beds.giveUp(true, Beds.GIVE_UP_MS), "drei Minuten ohne Bett oder Wolle");
        assertTrue(Beds.giveUp(true, 600_000), "Run 24: zehn Minuten gehangen");
        assertFalse(Beds.giveUp(false, 600_000), "Betten sind da: nichts aufzugeben");
    }

    @Test
    @DisplayName("E8.7 Obsidian gehoert zum Bettentrick: ohne Bett geht es ohne Obsidian ins Portal")
    void obsidianOnlyWithBeds() {
        assertFalse(Beds.needsObsidian(false, false), "run-45: 42 Minuten Umweg fuer einen Block, den er nie gebraucht haette");
        assertTrue(Beds.needsObsidian(true, false), "mit Betten wie bisher");
        assertFalse(Beds.needsObsidian(true, true), "schon da");
    }
}
