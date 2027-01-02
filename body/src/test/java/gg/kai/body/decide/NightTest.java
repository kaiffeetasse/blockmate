package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U9.1: Was tun, wenn die Nacht kommt - schlafen, einmauern oder unter der Erde weiterarbeiten? */
class NightTest {
    @Test
    @DisplayName("am Tag wird gearbeitet, auch mit Bett und Bloecken")
    void dayIsForWorking() {
        assertFalse(Night.isNight(6000, false));
        assertEquals(Night.Choice.KEEP_WORKING, Night.choose(6000, false, false, true, true));
        assertFalse(Night.isNight(12999, false));
    }

    @Test
    @DisplayName("nachts wird es ab 13000 dunkel bis 23000")
    void nightWindow() {
        assertTrue(Night.isNight(13000, false));
        assertTrue(Night.isNight(18000, false));
        assertTrue(Night.isNight(22999, false));
        assertFalse(Night.isNight(23000, false));
        assertTrue(Night.isNight(6000, true), "Gewitter macht auch mittags dunkel");
        assertTrue(Night.isNight(24000L + 18000L, false), "Tageszeit laeuft ueber 24000 weiter");
    }

    @Test
    @DisplayName("nachts draussen: mit Bett schlafen, sonst einmauern")
    void outsideAtNight() {
        assertEquals(Night.Choice.SLEEP, Night.choose(18000, false, false, true, true));
        assertEquals(Night.Choice.WALL_IN, Night.choose(18000, false, false, false, true));
        assertEquals(Night.Choice.KEEP_WORKING, Night.choose(18000, false, false, false, false),
                "ohne Bett und ohne Bloecke kann er nur weiterarbeiten");
    }

    @Test
    @DisplayName("ein Bett hilft nur in der Oberwelt, im Nether explodiert es")
    void bedsOnlyInOverworld() {
        assertTrue(Night.bedWorks(true, true));
        assertFalse(Night.bedWorks(false, true));
        assertFalse(Night.bedWorks(true, false));
    }

    @Test
    @DisplayName("unter der Erde arbeitet er weiter, ein Bett beendet die Nacht trotzdem")
    void undergroundKeepsWorking() {
        assertEquals(Night.Choice.KEEP_WORKING, Night.choose(18000, false, true, false, true));
        assertEquals(Night.Choice.SLEEP, Night.choose(18000, false, true, true, true));
    }

    @Test
    @DisplayName("U9.5 Gewitter am Tag ohne Bett: weiterarbeiten")
    void stormByDay() {
        assertEquals(Night.Choice.KEEP_WORKING, Night.choose(2208, true, false, false, true), "run-46: bis zum Ende eingemauert");
        assertEquals(Night.Choice.WALL_IN, Night.choose(18000, true, false, false, true));
        assertEquals(Night.Choice.SLEEP, Night.choose(6000, true, false, true, true));
    }
}
