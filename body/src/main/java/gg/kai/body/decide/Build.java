package gg.kai.body.decide;

/**
 * E5.4: Bauen in Reichweite - erst hingehen, dann Baritone bauen lassen.
 *
 * Baritone baut nur, was es erreicht. Steht das Ziel weit weg (Run 20/21: der Cast-Platz fuer das Portal lag
 * bei y = -55, 250 bis 330 Bloecke entfernt in einer Hoehle), sucht der Builder endlos nach einem Weg und der
 * Bot steht still. Deshalb: erst normal hingehen, bis das Ziel in Reichweite ist.
 */
public final class Build {
    /** Bis hierhin gilt das Ziel als in Reichweite (Bloecke). */
    public static final double NEAR = 4.0;

    private Build() {
    }

    /** @param distance Abstand vom Bot zum Baublock in Bloecken */
    public static boolean walkFirst(double distance) {
        return distance > NEAR;
    }
}
