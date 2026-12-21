package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** B25.1: ohne Auftrag arbeiten, ohne etwas kaputt zu machen. */
class HomesteadTest {
    @Test
    @DisplayName("ablegen nur in eigene Truhen oder in eine, die frei neben dem Feld steht")
    void chest() {
        assertTrue(Homestead.mayStore(true, true, 8));
        assertTrue(Homestead.mayStore(false, false, 2));
        assertFalse(Homestead.mayStore(false, false, 8));
        assertFalse(Homestead.mayStore(false, true, 2));
        assertFalse(Homestead.mayStore(true, false, 30));
    }

    @Test
    @DisplayName("ein Holzpfeiler, ein Haus oder ein Riesenbaum ist nichts zum Faellen")
    void tree() {
        assertTrue(Homestead.tree(true, 5, 40, false));
        assertFalse(Homestead.tree(true, 5, 0, false));
        assertFalse(Homestead.tree(true, 5, 40, true));
        assertFalse(Homestead.tree(false, 5, 40, false));
        assertFalse(Homestead.tree(true, 20, 90, false));
        assertFalse(Homestead.treeFarm(1));
        assertTrue(Homestead.treeFarm(3));
    }

    @Test
    @DisplayName("in jedes Beet kommt, was dort stand")
    void sow() {
        assertEquals("carrot", Homestead.sow("carrot", "wheat_seeds", List.of("wheat_seeds", "carrot")));
        assertEquals("wheat_seeds", Homestead.sow(null, "wheat_seeds", List.of("carrot", "wheat_seeds")));
        assertEquals("potato", Homestead.sow(null, null, List.of("potato")));
        assertNull(Homestead.sow(null, "wheat_seeds", List.of("carrot")));
        assertNull(Homestead.sow(null, null, List.of()));
    }

    @Test
    @DisplayName("in die Truhe kommt nur die Ernte, nicht was er schon hatte")
    void store() {
        assertEquals(9, Homestead.store("wheat", 64, 73, 0));
        assertEquals(0, Homestead.store("wheat", 5, 3, 0));
        assertEquals(0, Homestead.store("wheat_seeds", 0, 20, 40));
        assertEquals(8, Homestead.store("wheat_seeds", 0, 40, 40));
        assertEquals(2, Homestead.store("carrot", 0, 10, 4));
        assertEquals(10, Homestead.store("carrot", 0, 10, 40));
    }
}
