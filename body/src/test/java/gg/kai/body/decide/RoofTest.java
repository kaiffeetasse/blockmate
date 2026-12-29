package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals; import static org.junit.jupiter.api.Assertions.assertFalse; import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U13.3: wuetender Enderman - unter ein 2 hohes Dach, wenn es geht. */
class RoofTest {
    private static Roof.Action choose(double angry, boolean otherCloser, boolean hunting, boolean roofNear,
                                      int missing, int blocks) {
        return Roof.choose(angry, otherCloser, hunting, roofNear, missing, blocks);
    }

    @Test
    @DisplayName("wuetend, nah, genug Bloecke: Dach bauen")
    void build() {
        assertEquals(Roof.Action.BUILD, choose(8, false, false, false, Roof.BLOCKS, Roof.BLOCKS));
        assertEquals(Roof.Action.BUILD, choose(Roof.NEAR, false, false, false, 3, 3), "halbes Dach steht schon");
    }

    @Test
    @DisplayName("ein Dach in der Naehe wird genutzt, auch ohne Bloecke")
    void use() {
        assertEquals(Roof.Action.USE, choose(8, false, false, true, Roof.BLOCKS, 0));
        assertEquals(Roof.Action.USE, choose(8, false, false, false, 0, 0), "er steht schon darunter");
    }

    @Test
    @DisplayName("sonst wie bisher")
    void asBefore() {
        assertEquals(Roof.Action.NONE, choose(Double.MAX_VALUE, false, false, true, 0, 64), "kein wuetender");
        assertEquals(Roof.Action.NONE, choose(Roof.NEAR + 1, false, false, true, 0, 64), "zu weit weg");
        assertEquals(Roof.Action.NONE, choose(8, true, false, true, 0, 64), "er jagt wohl einen anderen Spieler");
        assertEquals(Roof.Action.NONE, choose(8, false, true, true, 0, 64), "Perlenjagd: gewollt wuetend");
        assertEquals(Roof.Action.NONE, choose(8, false, false, false, Roof.BLOCKS, Roof.BLOCKS - 1), "zu wenig");
        assertEquals(Roof.Action.NONE, choose(8, false, false, false, -1, 64), "kein Platz");
    }

    @Test
    void endermanInsideIsNotWalledIn() {   // steht er schon unter dem geplanten Dach, bleibt sein Weg hinaus offen
        assertTrue(Roof.inside(1.0, 0.0));
        assertTrue(Roof.inside(0.0, 0.0));
        assertFalse(Roof.inside(2.0, 0.0));
        assertFalse(Roof.mayPlace(1, 0, 1.0, 0.0));   // in ihm
        assertFalse(Roof.mayPlace(1, 1, 1.0, 0.0));   // auf seiner Seite
        assertTrue(Roof.mayPlace(-1, 0, 1.0, 0.0));   // gegenueber
        assertTrue(Roof.mayPlace(0, 0, 1.0, 0.0));    // die Mitte
        assertTrue(Roof.mayPlace(1, 0, 2.5, 0.0));    // er ist draussen
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) assertFalse(Roof.mayPlace(x, z, 0.0, 0.0));   // er steht im Bot
        }
    }
}
