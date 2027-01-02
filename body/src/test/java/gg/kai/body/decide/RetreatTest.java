package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U2.1: wann zieht er sich zurueck — nach Leben, Gegnern und Essen. */
class RetreatTest {
    @Test
    @DisplayName("ohne Gegner oder gesund: kein Rueckzug")
    void noNeedToRetreat() {
        assertFalse(Retreat.now(4f, 0, false), "kein Gegner");
        assertFalse(Retreat.now(15f, 3, false), "gesund");
    }

    @Test
    @DisplayName("drei Herzen oder weniger: immer zurueck, auch mit Essen")
    void criticalAlwaysRetreats() {
        assertTrue(Retreat.now(6f, 1, true));
        assertTrue(Retreat.now(4f, 1, true));
    }

    @Test
    @DisplayName("verletzt ohne Essen: zurueck, weil er sich nicht heilen kann")
    void noFoodMeansRetreat() {
        assertTrue(Retreat.now(8.5f, 1, false));
    }

    @Test
    @DisplayName("verletzt mit Essen: bleibt bei einem Gegner, weicht bei Uebermacht")
    void foodDecidesWithOneEnemy() {
        assertFalse(Retreat.now(8.5f, 1, true), "einer, mit Essen");
        assertTrue(Retreat.now(8.5f, 2, true), "zwei Gegner");
    }

    @Test
    @DisplayName("U2.1 Uebermacht: ab drei Gegnern schon ueber fuenf Herzen zurueck")
    void outnumberedRetreatsEarlier() {
        assertTrue(Retreat.now(13.5f, 3, true), "drei Gegner, sieben Herzen");
        assertFalse(Retreat.now(15f, 3, true), "drei Gegner, noch gesund");
        assertFalse(Retreat.now(12f, 2, true), "zwei Gegner mit Essen: bleibt");
    }

    @Test
    @DisplayName("Gegner am Koerper oder lange Flucht ohne Abstand: sofort mauern")
    void wallInWhenCornered() {
        assertTrue(Retreat.wallNow(9f, 3.5, 0L), "Gegner direkt daneben");
        assertFalse(Retreat.wallNow(9f, 12.0, 1_000L), "noch Abstand, frisch");
        assertTrue(Retreat.wallNow(9f, 12.0, Retreat.FLEE_MS), "Flucht bringt nichts");
        assertTrue(Retreat.wallNow(6f, 12.0, 2_000L), "kritisch und schon kurz gelaufen");
        assertFalse(Retreat.wallNow(8f, 12.0, 2_000L), "noch ok, erst kurz");
        assertFalse(Retreat.wallNow(9f, 20.0, 20_000L), "lange weg, Gegner weit");
    }

    @Test
    @DisplayName("beim Herauskommen wieder verletzt: neu entscheiden statt weiter die Mauer abbauen")
    void hurtWhileLeaving() {
        assertTrue(Retreat.startOver(7f, 1), "U1.2: Schuetze trifft ihn beim Abbauen");
        assertFalse(Retreat.startOver(7f, 0), "kein Gegner, in Ruhe heraus");
        assertFalse(Retreat.startOver(12f, 1), "noch gesund genug");
    }

    @Test
    @DisplayName("U2.4 Brennen zaehlt als ein Gegner mehr: Rueckzug bei sieben Herzen")
    void burningCountsAsEnemy() {
        assertTrue(Retreat.now(13.5f, 2, true, true), "zwei Gegner und brennt: Uebermacht, 13,5 hp");
        assertFalse(Retreat.now(13.5f, 2, true, false), "zwei Gegner, nicht am Brennen: weiter kaempfen");
        assertFalse(Retreat.now(3f, 0, true, true), "brennt, aber kein Gegner: keine Uebermacht");
        assertTrue(Retreat.now(5f, 1, true, true), "brennt mit einem Gegner: drei Herzen");
    }

    @Test
    @DisplayName("U2.6 Nahkampf-Schwarm: drei hoch bauen, nicht mauern")
    void up() {
        assertTrue(Retreat.up(16, 0, 4, 10), "run-46: 18 s im Schwarm, mit 95 Pflastersteinen gestorben");
        assertFalse(Retreat.up(2, 0, 4, 10), "zwei sind kein Schwarm");
        assertTrue(Retreat.crowd(10), "mit 10 verlor er im Labor einmal von dreimal: sofort hoch, nicht erst verletzt");
        assertFalse(Retreat.crowd(6), "mit 6 gewinnt er am Boden");
        assertFalse(Retreat.up(16, 1, 4, 10), "ein Skelett schiesst ihn oben ab, eine Spinne klettert");
        assertFalse(Retreat.up(16, 0, 2, 10), "zu wenige Bloecke");
        assertFalse(Retreat.up(16, 0, 4, 4), "Decke zu niedrig");
    }
}
