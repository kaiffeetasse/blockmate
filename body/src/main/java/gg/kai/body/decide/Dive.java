package gg.kai.body.decide;

/** E8.6 (run-45): Die Festung lag unter 28 Bloecken Meer. Die Wegsuche schwimmt nur oben, also taucht er selbst. */
public final class Dive {
    /** So lange darf die Wegsuche brauchen: sie gibt nach 5 s auf. */
    public static final long NO_PATH_MS = 8_000L;
    /** Flacher findet er selbst einen Weg am Ufer. */
    public static final int DEEP = 3;
    /** Tiefer reicht die Luft nicht fuer Sinken, Graben und Zumachen. Tiefe Meere haben hoechstens gut 30. */
    public static final int TOO_DEEP = 36;
    /** Weiter zur Seite schwimmt er erst hin. */
    public static final int NEAR = 32;

    private Dive() {
    }

    /** Ertrinken kostet 2 Leben je Sekunde, ohne Reserve kaeme er nicht wieder hoch.
     *  @param water Wasser unter den Fuessen in Bloecken, @param goalBelow so viel tiefer als die Fuesse liegt das Ziel */
    public static boolean start(int water, int goalBelow, double aside, long msWithoutPath, double health, boolean fullAir) {
        return water >= DEEP && water <= TOO_DEEP && goalBelow > water && aside <= NEAR && msWithoutPath >= NO_PATH_MS && health >= 14 && fullAir;
    }

    /** So lange ohne Fortschritt an einem Block, dann loslassen und neu ansetzen. */
    public static boolean regrip(long msWithoutProgress) {
        return msWithoutProgress >= 2_000L;
    }

    /** Umkehren, solange die Luft fuer den Rueckweg fast reicht: hinauf geht es mit 3,4 Bloecken je Sekunde. */
    public static final long SURFACE_MS = 4_000L;

    public static boolean surface(long msWithoutProgress) {
        return msWithoutProgress >= SURFACE_MS;
    }
}
