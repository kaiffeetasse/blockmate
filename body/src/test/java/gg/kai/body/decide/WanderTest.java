package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U7.4: der Suchursprung des Wanderns bleibt beim Bot. */
class WanderTest {
    @Test
    @DisplayName("U7.4 Suchursprung: neu ab hier, wenn der alte zu weit weg ist oder die Suche scheiterte")
    void renewsOrigin() {
        assertTrue(Wander.renew(0, true), "Fehlversuch: dort anfangen, wo er steht");
        assertTrue(Wander.renew(30, true), "Fehlversuch weit weg vom alten Ursprung");
        assertTrue(Wander.renew(Wander.KEEP_NEAR + 1, false), "Bot ist ueber die Grenze hinausgelaufen");
        assertFalse(Wander.renew(Wander.KEEP_NEAR, false), "gerade noch in Ordnung");
        assertFalse(Wander.renew(5, false), "nah am Ursprung, Suche laeuft: nichts anfassen");
        assertFalse(Wander.renew(0, false), "erster Tick: Ursprung ist die jetzige Stelle");
    }
}
