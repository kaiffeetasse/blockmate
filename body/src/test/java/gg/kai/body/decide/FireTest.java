package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U11.5: im Feuer ohne Wasser zuerst raus aus der Feuerzelle. */
class FireTest {
    @Test
    @DisplayName("U11.5 im Nether oder ohne Eimer: raus zuerst; im Regen/Overworld mit Eimer: loeschen")
    void moveOutFirst() {
        assertTrue(Fire.moveOutFirst(true, false, true), "Nether, kein Wasser");
        assertTrue(Fire.moveOutFirst(true, true, true), "Nether: Eimer verdampft");
        assertTrue(Fire.moveOutFirst(true, false, false), "Overworld ohne Eimer");
        assertFalse(Fire.moveOutFirst(true, true, false), "Overworld mit Wassereimer");
        assertFalse(Fire.moveOutFirst(false, false, true), "kein Feuer");
    }
}
