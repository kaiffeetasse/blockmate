package gg.kai.body.decide;

/**
 * U13.3: Ein wuetender Enderman (2,9 hoch) passt nicht unter ein 2 hohes Dach. Unter einem 3x3 Dach, in der
 * Mitte, trifft er nicht (GAME_KNOWLEDGE, Endermen), seine Beine sind aber in Reichweite.
 */
public final class Roof {
    /** Weiter weg teleportiert ein jagender Enderman heran. */
    public static final double NEAR = 16;
    /** 3x3 Dach und zwei Bloecke Pfeiler, an dem die Mitte haengt. */
    public static final int BLOCKS = 11;

    public enum Action { NONE, USE, BUILD }

    private Roof() {
    }

    /** Steht der Enderman (0,6 breit) unter dem 3x3 Dach? Abstand zur Mitte des Dachs. */
    public static boolean inside(double x, double z) {
        return Math.max(Math.abs(x), Math.abs(z)) < 1.5 + 0.3;
    }

    /**
     * Darf dieser Dachblock (-1 bis 1 von der Mitte) jetzt gesetzt werden? Steht der Enderman darunter, bleibt seine
     * Seite offen: sonst haelt das Dach seinen Kopf fest und der Rueckstoss bekommt ihn nicht mehr hinaus.
     */
    public static boolean mayPlace(int blockX, int blockZ, double x, double z) {
        if (!inside(x, z)) return true;
        boolean inMiddle = Math.max(Math.abs(x), Math.abs(z)) < 0.5 + 0.3;
        return !inMiddle && blockX * x + blockZ * z <= 0;
    }

    /**
     * @param angry       Abstand zum naechsten wuetenden Enderman, sonst {@code Double.MAX_VALUE}
     * @param otherCloser ein anderer Spieler steht naeher an ihm: wohl dessen Kampf (der Client sieht nur "wuetend")
     * @param pearlHunt   er jagt selbst Endermen
     * @param roofNear    in der Naehe steht schon ein Dach
     * @param missing     Bloecke, die hier fuer ein Dach fehlen, -1: kein Platz
     * @param blocks      Bloecke, die er zum Setzen dabei hat
     */
    public static Action choose(double angry, boolean otherCloser, boolean pearlHunt, boolean roofNear,
                                int missing, int blocks) {
        if (angry > NEAR || otherCloser || pearlHunt) return Action.NONE;
        if (roofNear || missing == 0) return Action.USE;
        return missing > 0 && blocks >= missing ? Action.BUILD : Action.NONE;
    }
}
