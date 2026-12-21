package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U5.1: weggehen oder nicht nach dem Tod. */
class DeathRunTest {
    @Test
    @DisplayName("U5.1 geht nur bei Wertvollem in derselben Dimension und in Reichweite zurueck")
    void decidesTrip() {
        assertTrue(DeathRun.worthIt(true, 40, true), "nah und wertvoll");
        assertTrue(DeathRun.worthIt(true, DeathRun.REACH, true), "gerade noch in Reichweite");
        assertFalse(DeathRun.worthIt(true, DeathRun.REACH + 1, true), "zu weit, die Items sind vorher weg");
        assertFalse(DeathRun.worthIt(false, 40, true), "andere Dimension, nicht in fuenf Minuten zu schaffen");
        assertFalse(DeathRun.worthIt(true, 40, false), "nichts Wertvolles dabei gehabt");
        assertFalse(DeathRun.worthIt(false, 5000, false), "nichts spricht dafuer");
    }
}
