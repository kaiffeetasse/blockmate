package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E5.4: erst hingehen, dann bauen. */
class BuildTest {
    @Test
    @DisplayName("E5.4 weiter weg als in Reichweite: erst hingehen")
    void walkFirst() {
        assertFalse(Build.walkFirst(0.0), "steht dran");
        assertFalse(Build.walkFirst(3.5), "in Reichweite");
        assertFalse(Build.walkFirst(Build.NEAR), "genau an der Grenze");
        assertTrue(Build.walkFirst(4.5), "einen Schritt weiter");
        assertTrue(Build.walkFirst(250.0), "Run 21: Cast 250 Bloecke entfernt");
    }
}
