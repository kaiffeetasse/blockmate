package gg.kai.body.decide;

/**
 * E7.1: Im Warped Forest ist gerade kein Enderman da. Kurz warten (sie spawnen nach), dann herumgehen und
 * suchen; wer stehen bleibt, sieht keine neuen (Run 27: Stillstand bis zum Abbruch).
 */
public final class PearlWait {
    public static final double SECONDS = 10;

    private PearlWait() {
    }

    public static boolean lookAround(double waitedSeconds) {
        return waitedSeconds >= SECONDS;
    }
}
