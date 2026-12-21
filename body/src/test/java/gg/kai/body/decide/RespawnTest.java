package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Nach dem Tod: genau eine Meldung, dann wieder Ruhe. */
class RespawnTest {
    @Test
    @DisplayName("meldet genau einmal, wenn er nach einem Tod wieder lebt")
    void onceAfterDeath() {
        Respawn respawn = new Respawn();
        assertFalse(respawn.revived(false), "am Anfang lebt er, keine Meldung");
        assertFalse(respawn.revived(true), "tot: noch nichts");
        assertFalse(respawn.revived(true), "immer noch tot");
        assertTrue(respawn.revived(false), "wieder da: eine Meldung");
        assertFalse(respawn.revived(false), "danach nicht noch einmal");
        respawn.revived(true);
        respawn.revived(false);
        assertFalse(respawn.revived(false), "auch beim zweiten Mal nur einmal");
    }
}
