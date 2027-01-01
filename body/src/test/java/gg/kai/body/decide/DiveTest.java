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
    @DisplayName("E8.6 Luft leer und wenig Leben: auftauchen")
    void surfaces() {
        assertTrue(Dive.surface(11, true));
        assertFalse(Dive.surface(20, true), "ein paar Sekunden ohne Luft haelt er aus");
        assertFalse(Dive.surface(8, false), "noch Luft");
    }
}
