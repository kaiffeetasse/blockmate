package gg.kai.body.decide;

/**
 * U11.5: Brennen im Nether - was zuerst?
 *
 * Ohne Wasser (im Nether verdampft der Eimer, "ultrawarm") hilft es nicht, den Feuerblock zu schlagen,
 * waehrend man in ihm steht: man brennt weiter. Erst raus aus der Feuerzelle, dann den Rest erledigt das
 * Ausbrennen. Run 19: Ankunft im Portal-Feuer, 60 s gebrannt, 20 -> 0 hp.
 */
public final class Fire {
    private Fire() {
    }

    /**
     * @param fireTouching ein Feuerblock beruehrt den Bot
     * @param hasWater er hat einen Wassereimer
     * @param ultrawarm Nether/End-Dimension: Wasser verdampft
     */
    public static boolean moveOutFirst(boolean fireTouching, boolean hasWater, boolean ultrawarm) {
        if (!fireTouching) return false;
        return ultrawarm || !hasWater;
    }
}
