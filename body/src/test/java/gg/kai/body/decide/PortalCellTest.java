package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U7.7: nur die untere Zelle eines Nether-Portals ist als Ziel erreichbar. */
class PortalCellTest {
    @Test
    @DisplayName("U7.7 untere Portalszelle auf Rahmen ist ein Ziel, die obere nicht")
    void enterable() {
        assertTrue(PortalCell.enterable(true, true, false), "untere Zelle, Rahmen darunter");
        assertFalse(PortalCell.enterable(true, false, true), "obere Zelle: darunter ist Portal (Run 17)");
        assertFalse(PortalCell.enterable(true, true, true), "doppelt Portal darunter");
        assertFalse(PortalCell.enterable(false, true, false), "kein Portal");
        assertFalse(PortalCell.enterable(true, false, false), "Portal ohne Boden darunter");
    }
}
