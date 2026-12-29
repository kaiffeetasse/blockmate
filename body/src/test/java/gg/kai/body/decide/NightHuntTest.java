package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E7.1: Wer Endermen jagt, arbeitet nachts. */
class NightHuntTest {
    @Test
    @DisplayName("Endermenjagd: nicht einmauern und nicht schlafen")
    void hunting() {
        assertEquals(Night.Choice.KEEP_WORKING, Night.choose(18000, false, false, false, true, true));
        assertEquals(Night.Choice.KEEP_WORKING, Night.choose(18000, false, false, true, true, true));
    }

    @Test
    @DisplayName("ohne Jagd wie bisher")
    void asBefore() {
        assertEquals(Night.Choice.WALL_IN, Night.choose(18000, false, false, false, true, false));
        assertEquals(Night.Choice.SLEEP, Night.choose(18000, false, false, true, true, false));
    }
}
