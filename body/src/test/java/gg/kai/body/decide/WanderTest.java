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

    @Test
    @DisplayName("U7.16 Erkunden findet dreimal keinen Weg: geradeaus woanders hin, jedes Mal in eine andere Richtung")
    void walksAwayAfterFailedSearches() {
        assertFalse(Wander.walkAway(0), "Suche laeuft");
        assertFalse(Wander.walkAway(2), "zwei Fehlversuche kommen vor");
        assertTrue(Wander.walkAway(3), "run-43: 492 Fehlversuche an derselben Stelle, 18 Minuten Stillstand");
        var seen = new java.util.HashSet<String>();
        for (int i = 0; i < 8; i++) {
            int[] step = Wander.direction(i);
            assertTrue(Math.abs(Math.hypot(step[0], step[1]) - Wander.DETOUR) < 2, "so weit, dass die Suche neu ansetzt");
            seen.add(step[0] + " " + step[1]);
        }
        assertTrue(seen.size() == 8, "acht verschiedene Richtungen");
        int[] first = Wander.direction(0), second = Wander.direction(1);
        assertTrue(first[0] * second[0] + first[1] * second[1] < 0, "nach einem Fehlschlag nicht fast dieselbe Richtung");
    }
}
