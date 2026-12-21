package gg.kai.body.decide;

/** E10: Drache. Was tut er gerade, und lohnt sich ein Angriff ueberhaupt? */
public final class Dragon {
    private Dragon() {
    }

    public enum Phase { FLYING, LANDING, PERCHING }

    /**
     * @param landing           er fliegt den Brunnen an (LANDING, LANDING_APPROACH, TAKEOFF)
     * @param sittingOrHovering er sitzt am Brunnen oder schwebt direkt darueber (Phase.isSittingOrHovering)
     */
    public static Phase phase(boolean landing, boolean sittingOrHovering) {
        if (sittingOrHovering) return Phase.PERCHING;
        if (landing) return Phase.LANDING;
        return Phase.FLYING;
    }

    /**
     * E10.2: Jeder lebende Kristall heilt ihn, 1 HP alle 0,5 s mit weissem Strahl. Erst wenn keiner mehr lebt,
     * bleibt Schaden sitzen.
     */
    public static boolean attack(int crystalsAlive) {
        return crystalsAlive <= 0;
    }
}
