package gg.kai.body.decide;

/**
 * U10: Abstand zum Creeper halten oder schlagen und dann weg (Labor U10.2, body/lab/creeper.py).
 * Ein Creeper zuendet innerhalb von drei Bloecken (1,5 s Zuendschnur) und hoert erst ueber sieben
 * Bloecken auf. Ein Schlag aus Reichweite (KillAura trifft bis ~6 Bloecke), dann Abstand: so
 * kommt er nie zum Zuenden.
 */
public final class Creeper {
    /** Ab hier ist er ausserhalb der Zuendung: nah dran wird gearbeitet, nicht weggelaufen. */
    public static final double SAFE = 8.0;

    public enum Action { HIT, BACK_OFF, IGNORE }

    private Creeper() {
    }

    /**
     * @param distance  Entfernung zum naechsten Creeper in Bloecken
     * @param fusing    die Zuendschnur brennt schon (Rauch)
     * @param hasWeapon er hat eine Waffe, um zu schlagen
     */
    public static Action choose(double distance, boolean fusing, boolean hasWeapon) {
        if (fusing) return Action.BACK_OFF;       // erst weg, sonst reisst die Explosion ihn mit
        if (distance > SAFE) return Action.IGNORE; // weit genug weg, nichts zu tun
        if (!hasWeapon) return Action.BACK_OFF;    // ohne Waffe nur Abstand halten
        return Action.HIT;                         // schlagen; sobald er zuendet, greift oben BACK_OFF
    }
}
