package gg.kai.body.decide;

/**
 * E8.5: Betten fuer den Drachen sind optional - ohne Fortschritt weiterziehen.
 *
 * Run 24: nach den Augen stand er 10 Minuten an "Getting beds before stronghold search" (10 Betten sollten es
 * sein): kein Schaf war erreichbar (Baritone rechnete im Sekundentakt ~185 000 Zuege), die Bettsuche wechselte
 * zwischen Dorfbetten abbauen und Wolle sammeln, die Stuck-Kette feuerte im 60-s-Takt und der Lauf endete im
 * Stillstand. Ein Spieler haette nach ein paar Minuten ohne ein einziges Schaf aufgegeben und waere ohne Betten
 * in den End gegangen - der Weg, der in Run 23 bis zum Drachen kam ("No beds, regular strats").
 */
public final class Beds {
    /** So lange ohne neue Betten oder Wolle, dann geht es ohne Betten weiter (ms). */
    public static final long GIVE_UP_MS = 180_000L;

    private Beds() {
    }

    /** Betten-Plan aufgeben? Ja, wenn er noch Betten braucht und GIVE_UP_MS nichts dazugekommen ist. */
    public static boolean giveUp(boolean stillNeedsBeds, long sinceLastProgressMs) {
        return stillNeedsBeds && sinceLastProgressMs >= GIVE_UP_MS;
    }

    /** E8.7: Nur der Bettentrick setzt Obsidian neben den Drachenbrunnen. In run-45 kostete der Umweg 42 Minuten. */
    public static boolean needsObsidian(boolean hasBed, boolean hasObsidian) {
        return hasBed && !hasObsidian;
    }
}
