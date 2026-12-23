package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U8.5: ohne Rauchfang tut es der Ofen. */
class CookingTest {
    @Test
    @DisplayName("U8.5 Rauchfang oder Ofen: mit Ofen und ohne Rauchfang wird im Ofen gebraten")
    void ovenInsteadOfSmoker() {
        assertTrue(Cooking.oven(false, false, true), "Run 26: Ofen im Inventar, kein Rauchfang");
        assertFalse(Cooking.oven(true, false, true), "Rauchfang in Reichweite");
        assertFalse(Cooking.oven(false, true, true), "Rauchfang im Inventar");
        assertFalse(Cooking.oven(false, false, false), "nichts da: dann eben bauen");
    }
}
