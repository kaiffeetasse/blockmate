package gg.kai.body.decide;

/** E8.6 (run-45): Die Festung lag unter 28 Bloecken Meer. Die Wegsuche schwimmt nur oben, also taucht er selbst. */
public final class Dive {
    /** So lange darf die Wegsuche brauchen: sie gibt nach 5 s auf. */
    public static final long NO_PATH_MS = 8_000L;
    /** Flacher findet er selbst einen Weg am Ufer. */
    public static final int DEEP = 3;
    /** Weiter zur Seite schwimmt er erst hin. */
    public static final int NEAR = 32;

    private Dive() {
    }

    /** Ertrinken kostet 2 Leben je Sekunde, ohne Reserve kaeme er nicht wieder hoch.
     *  @param water Wasser unter den Fuessen in Bloecken, @param goalBelow so viel tiefer als die Fuesse liegt das Ziel */
    public static boolean start(int water, int goalBelow, double aside, long msWithoutPath, double health, boolean fullAir) {
        return water >= DEEP && goalBelow > water && aside <= NEAR && msWithoutPath >= NO_PATH_MS && health >= 14 && fullAir;
    }

    /** Aus 30 Bloecken Tiefe dauert das Auftauchen gut 5 s, also hoechstens 10 Leben. */
    public static boolean surface(double health, boolean outOfAir) {
        return outOfAir && health <= 11;
    }
}
