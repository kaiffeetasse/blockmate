package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U7.1: kein Fortschritt fuer 60 Sekunden: erst ein anderer Weg, dann ein anderes Ziel. */
class StuckTest {
    @Test
    @DisplayName("bewegt oder aendert er sich, ist er nicht steckengeblieben")
    void progress() {
        assertTrue(Stuck.progress(1.0, 0), "einen Block weiter");
        assertTrue(Stuck.progress(0.0, 1), "einen Block oder ein Item geaendert");
        assertFalse(Stuck.progress(0.4, 0), "nur ein bisschen gewackelt");
    }

    @Test
    @DisplayName("unter 60 Sekunden ohne Fortschritt: weiter wie bisher")
    void keepsGoing() {
        assertFalse(Stuck.stuck(59_999L));
        assertEquals(Stuck.KEEP, Stuck.next(59_999L, 3));
    }

    @Test
    @DisplayName("60 Sekunden ohne Fortschritt: erst einen anderen Weg versuchen")
    void otherPathFirst() {
        assertTrue(Stuck.stuck(60_000L));
        assertEquals(Stuck.OTHER_PATH, Stuck.next(60_000L, 0));
    }

    @Test
    @DisplayName("auch der andere Weg haengt: anderes Ziel statt wieder derselbe Weg")
    void otherGoalAfterwards() {
        assertEquals(Stuck.OTHER_GOAL, Stuck.next(60_000L, 1));
        assertEquals(Stuck.OTHER_GOAL, Stuck.next(120_000L, 2));
    }

    @Test
    @DisplayName("U7.6 Versuch mit Erfolg: kurze Frist, dann anderes Ziel. Ohne Erfolg: normale Frist (kein Leerlauf)")
    void retryAfterFailedAttempt() {
        assertEquals(Stuck.RETRY_MS, Stuck.waitAfterAttempt(true), "Fortschritt: kurze Frist");
        assertEquals(Stuck.LIMIT_MS, Stuck.waitAfterAttempt(false), "nichts geschafft: normale Frist");
        assertTrue(Stuck.RETRY_MS < Stuck.LIMIT_MS);
        // Anker um LIMIT-RETRY zurueckgesetzt heisst: nach RETRY ist die Frist voll
        assertEquals(Stuck.OTHER_GOAL, Stuck.next(Stuck.LIMIT_MS - Stuck.RETRY_MS + Stuck.RETRY_MS, 1));
        // Ohne Erfolg bleibt der Anker bei now: die Frist ist erst nach LIMIT wieder voll, dazwischen KEEP
        assertEquals(Stuck.KEEP, Stuck.next(Stuck.RETRY_MS, 1));
    }

    @Test
    @DisplayName("U7.8 Huepfen auf der Stelle ist kein Fortschritt")
    void bouncingIsNoProgress() {
        assertEquals(0.0, Stuck.walked(0, 1.25, 0), 1e-9, "nur hoch und runter");
        assertFalse(Stuck.progress(Stuck.walked(0, 1.25, 0), 0), "Sprung zaehlt nicht");
        assertTrue(Stuck.progress(Stuck.walked(1.1, 0.4, 0), 0), "einen Block zur Seite");
        assertFalse(Stuck.progress(Stuck.walked(0.6, 2.0, 0.6), 0), "schraeg hoch: 0.85 waagerecht");
    }

    @Test
    @DisplayName("U7.9 Inventarflackern zaehlt erst, wenn die Aenderung stehen bleibt")
    void inventoryMustSettle() {
        String a = "{dirt=5}", b = "{dirt=5, raw_gold=1}";
        assertFalse(Stuck.settled(b, a, b, 200), "eben erst aufgetaucht");
        assertTrue(Stuck.settled(b, a, b, Stuck.SETTLE_MS), "eine Sekunde stabil");
        assertFalse(Stuck.settled(a, a, b, 5_000), "wieder weg: kein Fortschritt");
        assertFalse(Stuck.settled(b, a, "{dirt=5, raw_gold=2}", 5_000), "andere Aenderung als die schwebende");
    }

    @Test
    @DisplayName("U7.14 Lauf 39: ohne Hacke unter der Erde graebt er sich nach oben")
    void digsUpWithoutPickaxe() {
        assertTrue(Stuck.digUp(true, false, true, Stuck.LIMIT_MS));
        assertFalse(Stuck.digUp(true, false, true, Stuck.LIMIT_MS - 1), "erst eine Minute normal versuchen");
        assertFalse(Stuck.digUp(true, true, true, Stuck.LIMIT_MS), "mit Hacke findet er den Weg");
        assertFalse(Stuck.digUp(true, false, false, Stuck.LIMIT_MS), "schon oben");
        assertFalse(Stuck.digUp(false, false, true, Stuck.LIMIT_MS), "er will gar keine Hacke, z.B. im Haus");
    }
}
