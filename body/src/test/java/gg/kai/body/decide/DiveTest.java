package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E8.6: wann er zum Meeresgrund taucht und wann er umkehrt. */
class DiveTest {
    @Test
    @DisplayName("E8.6 Ziel unter dem Meeresgrund und kein Weg: tauchen")
    void dives() {
        assertTrue(Dive.start(28, 94, 0, 8_000, 15.6, true), "run-45: 42 Minuten ueber der Festung");
        assertFalse(Dive.start(28, 94, 0, 2_000, 20, true), "die Wegsuche laeuft noch");
        assertFalse(Dive.start(2, 94, 0, 60_000, 20, true), "flaches Wasser");
        assertFalse(Dive.start(28, 10, 0, 60_000, 20, true), "Ziel im Wasser");
        assertFalse(Dive.start(28, 94, 200, 60_000, 20, true), "erst hinschwimmen");
        assertFalse(Dive.start(28, 94, 0, 60_000, 10, true), "zu schwach");
        assertFalse(Dive.start(28, 94, 0, 60_000, 20, false), "erst Luft holen");
    }

    @Test
    @DisplayName("E8.6 Graben haengt: loslassen, dann umkehren, solange die Luft fuer den Rueckweg reicht")
    void turnsBack() {
        assertFalse(Dive.regrip(1_000), "ein Block Stein dauert unter Wasser gut eine Sekunde");
        assertTrue(Dive.regrip(2_000));
        assertFalse(Dive.surface(3_000), "erst neu ansetzen");
        assertTrue(Dive.surface(4_000), "Nachspiel von run-45: nach 10 s kam er mit 1,9 Leben oben an");
        // Aus 28 Bloecken: 7 s hinunter, 4 s haengen, 8,4 s hinauf. Ohne Luft kostet jede Sekunde 2 Leben.
        double withoutAir = 7 + Dive.SURFACE_MS / 1_000.0 + 28 * 0.3 - 15;
        assertTrue(14 - 2 * withoutAir > 4, "auch mit 14 Leben gestartet kommt er sicher hoch");
    }

    @Test
    @DisplayName("E8.6 zu tief fuer einen Atemzug: nicht tauchen")
    void notTooDeep() {
        assertFalse(Dive.start(60, 120, 0, 60_000, 20, true));
    }
}
