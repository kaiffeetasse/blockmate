package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U10.1: Abstand halten oder schlagen und dann weg. */
class CreeperTest {
    @Test
    @DisplayName("weit weg: ignorieren")
    void farAway() {
        assertEquals(Creeper.Action.IGNORE, Creeper.choose(9.0, false, true), "mit Waffe, ausserhalb SAFE");
        assertEquals(Creeper.Action.IGNORE, Creeper.choose(Creeper.SAFE + 0.1, false, false), "ohne Waffe, ausserhalb");
    }

    @Test
    @DisplayName("Zuendschnur brennt: immer weg, auch mit Schwert")
    void fusingBacksOff() {
        assertEquals(Creeper.Action.BACK_OFF, Creeper.choose(2.5, true, true), "direkt dran");
        assertEquals(Creeper.Action.BACK_OFF, Creeper.choose(6.0, true, true), "noch in Reichweite");
    }

    @Test
    @DisplayName("ohne Waffe: Abstand halten statt schlagen")
    void noWeaponKeepsDistance() {
        assertEquals(Creeper.Action.BACK_OFF, Creeper.choose(4.0, false, false));
        assertEquals(Creeper.Action.BACK_OFF, Creeper.choose(Creeper.SAFE, false, false));
    }

    @Test
    @DisplayName("mit Waffe: schlagen, sobald er in Reichweite ist")
    void weaponHits() {
        assertEquals(Creeper.Action.HIT, Creeper.choose(2.0, false, true));
        assertEquals(Creeper.Action.HIT, Creeper.choose(Creeper.SAFE, false, true));
    }
}
