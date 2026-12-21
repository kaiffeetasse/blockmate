package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.kai.body.decide.Dragon.Phase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E10.1, E10.2 */
class DragonTest {
    @Test
    @DisplayName("E10.1 erkennt, ob der Drache fliegt, landet oder sitzt")
    void recognizesPhase() {
        assertEquals(Phase.FLYING, Dragon.phase(false, false), "kreist");
        assertEquals(Phase.LANDING, Dragon.phase(true, false), "fliegt den Brunnen an");
        assertEquals(Phase.PERCHING, Dragon.phase(false, true), "sitzt");
        assertEquals(Phase.PERCHING, Dragon.phase(true, true), "sitzt, egal was vorher war");
    }

    @Test
    @DisplayName("E10.2 greift erst an, wenn kein Kristall mehr heilt")
    void attacksOnlyWithoutCrystals() {
        assertFalse(Dragon.attack(10), "zehn Kristalle heilen ihn");
        assertFalse(Dragon.attack(1), "ein Kristall heilt ihn schon");
        assertTrue(Dragon.attack(0), "kein Kristall, Schaden bleibt sitzen");
    }
}
