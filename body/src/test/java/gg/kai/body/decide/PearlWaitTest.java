package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E7.1: ohne Enderman nur kurz warten. */
class PearlWaitTest {
    @Test
    @DisplayName("erst warten, dann suchen gehen")
    void shortWait() {
        assertFalse(PearlWait.lookAround(0));
        assertFalse(PearlWait.lookAround(PearlWait.SECONDS - 1));
        assertTrue(PearlWait.lookAround(PearlWait.SECONDS));
        assertTrue(PearlWait.lookAround(300));
    }
}
