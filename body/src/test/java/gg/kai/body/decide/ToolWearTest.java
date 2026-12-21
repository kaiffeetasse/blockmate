package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U12.1: Ersatzhacke bauen, bevor die alte bricht - nur wenn das Material schon da ist. */
class ToolWearTest {
    private static final int DIAMOND = 1561;

    @Test
    @DisplayName("U12.1 unter 10 % Haltbarkeit gilt als fast hin")
    void wornOut() {
        assertFalse(ToolWear.wornOut(0, DIAMOND), "neu");
        assertFalse(ToolWear.wornOut(DIAMOND - 157, DIAMOND), "10,05 % uebrig");
        assertTrue(ToolWear.wornOut(DIAMOND - 156, DIAMOND), "9,99 % uebrig");
        assertTrue(ToolWear.wornOut(DIAMOND - 10, DIAMOND), "gleich hin");
        assertFalse(ToolWear.wornOut(5, 0), "kaputte Angabe");
    }

    @Test
    @DisplayName("U12.1 Ersatz nur, wenn er sofort gebaut werden kann")
    void replaceNow() {
        assertTrue(ToolWear.replaceNow(true, 3, 2, 0, true), "Diamanten, Stoecke, Werkbank");
        assertTrue(ToolWear.replaceNow(true, 3, 2, 4, false), "Diamanten, Stoecke, 4 Planken");
        assertFalse(ToolWear.replaceNow(false, 9, 9, 9, true), "Hacke ist noch gut");
        assertFalse(ToolWear.replaceNow(true, 2, 9, 9, true), "zu wenig Diamanten");
        assertFalse(ToolWear.replaceNow(true, 9, 1, 9, true), "zu wenig Stoecke");
        assertFalse(ToolWear.replaceNow(true, 4, 2, 3, false), "weder Werkbank noch 4 Planken (Run 15)");
    }
}
