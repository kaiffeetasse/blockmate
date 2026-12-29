package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** E8.1: Festung aus zwei Wuerfen. */
class StrongholdTest {
    /** Wirft bei (100, -50) und 30 Bloecke quer dazu, wie LocateStrongholdCoordinatesTask. */
    private static double[] twoThrows(double x, double z) {
        double dx = x - 100, dz = z + 50, length = Math.hypot(dx, dz);
        double x2 = 100 + dz / length * 30, z2 = -50 - dx / length * 30;
        return Stronghold.locate(100, -50, dx / length * 12, dz / length * 12, x2, z2, (x - x2) / 90, (z - z2) / 90);
    }

    @Test
    @DisplayName("in jeder Himmelsrichtung gefunden, auch genau im Norden")
    void everyDirection() {
        for (int degrees = 0; degrees < 360; degrees++) {
            double x = 100 + 1500 * Math.sin(Math.toRadians(degrees)), z = -50 + 1500 * Math.cos(Math.toRadians(degrees));
            double[] found = twoThrows(x, z);
            assertNotNull(found, "Grad " + degrees);
            assertEquals(x, found[0], 0.01, "x bei Grad " + degrees);
            assertEquals(z, found[1], 0.01, "z bei Grad " + degrees);
        }
    }

    @Test
    @DisplayName("passen die Wuerfe nicht zusammen, gibt es kein Ergebnis")
    void noCrossing() {
        assertNull(Stronghold.locate(0, 0, 0, 5, 30, 0, 0, 5), "parallel");
        assertNull(Stronghold.locate(0, 0, 0, 5, 30, 0, 1, 5), "laufen auseinander, Schnitt liegt hinter ihm");
        assertNull(Stronghold.locate(0, 0, 0, 5, -30, 0, -1, 5), "auseinander zur anderen Seite");
        assertNull(Stronghold.locate(0, 0, 0, 5, 30, 0, -1, -5), "der zweite zeigt zu einer anderen Festung hinter ihm");
        assertNull(Stronghold.locate(0, 0, 0, 0, 30, 0, -1, 5), "das erste Auge flog nicht");
    }
}
