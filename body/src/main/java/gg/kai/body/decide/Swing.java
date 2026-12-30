package gg.kai.body.decide;

import java.util.List;

/**
 * U7.12: Pendelt er zwischen zwei Zielen? Die Prioritaeten haengen vom Abstand ab. Macht der Weg zum einen Ziel einen
 * Umweg, gewinnt unterwegs das andere, und auf dem Weg dorthin wieder das erste (Labor, Trial Chamber).
 */
public final class Swing {
    /** So lange bleibt er dann beim laufenden Ziel. */
    public static final int HOLD_SECONDS = 60;
    /** Laenger auseinander ist es kein Pendeln, sondern Arbeit im Wechsel (abbauen, schmelzen, abbauen). */
    public static final double PERIOD_SECONDS = 30;
    private static final double SAME_PLACE = 5;

    private Swing() {
    }

    /** Ein Wechsel von einem Ziel zum anderen, wo und wann. */
    public record Change(Object from, Object to, double x, double y, double z, double seconds) {
    }

    /** @param changes die letzten Wechsel, der neueste zuerst */
    public static boolean swings(List<Change> changes) {
        if (changes.size() < 3) return false;
        Change now = changes.get(0), back = changes.get(1), before = changes.get(2);
        return now.from.equals(before.from) && now.to.equals(before.to)
                && back.from.equals(now.to) && back.to.equals(now.from)
                && now.seconds - before.seconds <= PERIOD_SECONDS
                && Math.hypot(Math.hypot(now.x - before.x, now.y - before.y), now.z - before.z) <= SAME_PLACE;
    }
}
