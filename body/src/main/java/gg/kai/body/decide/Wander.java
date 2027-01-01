package gg.kai.body.decide;

/**
 * U7.4: wo der Wandertrieb weiter sucht.
 *
 * Run 14: auf der Suche nach einem Warped Forest lief der Bot 700 Bloecke weit; gesucht wurde aber weiter ab
 * dem Punkt, an dem das Wandern begann. Die naechsten Suchziele lagen hunderte Bloecke entfernt, baritones
 * Wegsuche (2 s) scheiterte alle 2 s (im Log "[Baritone] Failed"), und der Bot stand 10 Minuten still.
 * Neu: der Suchursprung folgt dem Bot; nach einem Fehlversuch faengt die Suche dort an, wo er gerade steht.
 */
public final class Wander {
    /** So weit darf der Suchursprung hinter dem Bot zurueckliegen. */
    public static final double KEEP_NEAR = 24;

    private Wander() {
    }

    /** @param distanceFromOrigin Abstand des Bot vom Suchursprung in Bloecken
     *  @param failed die letzte Wegsuche ist gescheitert (oder lief noch nie) */
    public static boolean renew(double distanceFromOrigin, boolean failed) {
        return failed || distanceFromOrigin > KEEP_NEAR;
    }

    /** U7.16: so weit weg liegen andere Erkundungsziele naeher. */
    public static final int DETOUR = 40;

    /** U7.16 (run-43): Am Lavameer scheiterte das Erkunden 492-mal an derselben Stelle, ein gewoehnliches Ziel fand
     *  von dort in jede Richtung einen Weg. */
    public static boolean walkAway(int failedInARow) {
        return failedInARow >= 3;
    }

    /** @return dx, dz. Aufeinanderfolgende Versuche liegen 135 Grad auseinander, acht verschiedene Richtungen. */
    public static int[] direction(int attempt) {
        double angle = Math.toRadians(135.0 * attempt);
        return new int[]{(int) Math.round(DETOUR * Math.cos(angle)), (int) Math.round(DETOUR * Math.sin(angle))};
    }
}
