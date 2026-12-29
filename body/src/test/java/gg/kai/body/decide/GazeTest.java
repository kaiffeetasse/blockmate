package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.kai.body.decide.Gaze.Head;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U13.1; in the game: U13.2 */
class GazeTest {
    /** Die Regel des Servers (GAME_KNOWLEDGE, "Endermen"), ohne Sicherheitsabstand. Yaw 0 schaut nach +z. */
    private static boolean stares(float yaw, float pitch, Head h) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        double d = Math.sqrt(h.x() * h.x() + h.y() * h.y() + h.z() * h.z());
        double dot = (-Math.sin(y) * Math.cos(p) * h.x() - Math.sin(p) * h.y() + Math.cos(y) * Math.cos(p) * h.z()) / d;
        return dot > 1 - 0.025 / d;
    }

    private static final Head AHEAD = new Head(0, 0, 10);

    private static float safe(float yaw, float pitch, Head... heads) {
        float result = Gaze.pitch(heads, new float[]{yaw}, pitch);
        assertTrue(result >= -90 && result <= 90, "pitch " + result);
        return result;
    }

    @Test
    @DisplayName("schaut nie auf den Kopf, sondern knapp daran vorbei")
    void looksPast() {
        assertTrue(stares(0, 0, AHEAD));
        float result = safe(0, 0, AHEAD);
        assertTrue(!stares(0, result, AHEAD), "pitch " + result);
        assertTrue(Math.abs(result) < 12, "nur knapp: " + result);
    }

    @Test
    @DisplayName("haelt Abstand, weil sich der Enderman bewegt")
    void keepsMargin() {
        float justBeside = 5; // bei 10 Bloecken starrt man bis 4,05 Grad
        assertTrue(!stares(0, justBeside, AHEAD));
        float result = safe(0, justBeside, AHEAD);
        assertTrue(result > justBeside, "pitch " + result);
    }

    @Test
    @DisplayName("je naeher der Kopf, desto groesser der Bogen")
    void distanceMatters() {
        float near = Math.abs(safe(0, 0, new Head(0, 0, 3))), far = Math.abs(safe(0, 0, new Head(0, 0, 40)));
        assertTrue(near > far + 3, near + " / " + far);
    }

    @Test
    @DisplayName("weit darueber, darunter oder daneben bleibt der Blick genau so")
    void leavesHarmlessAlone() {
        assertEquals(45f, safe(0, 45, AHEAD));
        assertEquals(-45f, safe(0, -45, AHEAD));
        assertEquals(0f, safe(90, 0, AHEAD));
        assertEquals(0f, safe(180, 0, AHEAD));
        assertEquals(12.5f, safe(37, 12.5f));
    }

    @Test
    @DisplayName("weicht bei mehreren Koepfen allen aus")
    void severalHeads() {
        Head[] heads = {AHEAD, new Head(0, -1.2, 10), new Head(0, 1.2, 10)};
        float result = safe(0, 0, heads);
        for (Head head : heads) assertTrue(!stares(0, result, head), "pitch " + result);
    }

    @Test
    @DisplayName("der Server dreht die Blickrichtung einen Tick spaeter: alter und neuer Yaw zaehlen")
    void oldYawToo() {
        float result = Gaze.pitch(new Head[]{AHEAD}, new float[]{90, 0}, 0);
        assertTrue(!stares(0, result, AHEAD) && result != 0, "pitch " + result);
    }

    @Test
    @DisplayName("Kopf genau darueber oder im Auge: kein NaN, Pitch bleibt gueltig")
    void degenerate() {
        float result = safe(0, -90, new Head(0, 3, 0));
        assertTrue(!stares(0, result, new Head(0, 3, 0)), "pitch " + result);
        assertEquals(20f, safe(0, 20, new Head(0, 0, 0)));
        safe(0, 0, new Head(0, 0, 0.01));
        safe(0, 90, new Head(0, -3, 0), new Head(0, 3, 0), new Head(0, 0, 0.5));
    }
}
