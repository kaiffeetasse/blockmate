package gg.kai.body.decide;

/**
 * U7.1: Steckenbleiben erkennen. Wer 60 Sekunden lang weder einen Block weiterkommt noch einen Block oder ein
 * Item veraendert, haengt fest. Dann erst denselben Auftrag auf einem anderen Weg versuchen, beim zweiten Mal
 * mit einem anderen Ziel.
 */
public final class Stuck {
    /** So lange ohne jeden Fortschritt, dann gilt der Lauf als haengend. */
    public static final long LIMIT_MS = 60_000L;

    /** U7.9: So lange muss eine Inventaraenderung stehen, bevor sie als Fortschritt zaehlt. */
    public static final long SETTLE_MS = 1_000L;

    /** U7.6: Wartezeit bis zum naechsten Versuch, wenn ein Ausbruchsversuch nichts gebracht hat. */
    public static final long RETRY_MS = 5_000L;

    /** Was er jetzt tun soll. */
    public static final int KEEP = 0;
    public static final int OTHER_PATH = 1;
    public static final int OTHER_GOAL = 2;

    private Stuck() {}

    /** Fortschritt ist mindestens ein Block Abstand vom letzten Fortschrittspunkt oder eine Aenderung. */
    public static boolean progress(double distance, int changes) {
        return distance >= 1.0 || changes > 0;
    }

    /**
     * U7.8: Der Abstand fuer den Fortschritt wird waagerecht gemessen. Huepfen auf der Stelle ist keiner:
     * Run 20 stand 10 Minuten auf x/z der gleichen Stelle (4.3, -7.7), aber y schwankte zwischen 62.3 und
     * 63.1 - die Stuck-Kette schwieg, weil der Sprung als "ein Block weiter" zaehlte, und der Lauf endete
     * im Stillstand.
     */
    public static double walked(double dx, double dy, double dz) {
        return Math.hypot(dx, dz);
    }

    public static boolean stuck(long millisWithoutProgress) {
        return millisWithoutProgress >= LIMIT_MS;
    }

    /**
     * U7.6: Wie lange nach dem Ende eines Ausbruchsversuchs gewartet wird. Hat der Versuch etwas gebracht
     * (Block weg, Stueck weiter), gleich noch einer mit anderem Ziel (Run 15: nach dem ersten Versuch kam
     * 11 Minuten lang kein zweiter). Hat er gar nichts gebracht, bleibt es bei der normalen Frist - sonst
     * reisst der 5-Sekunden-Takt die laufende Aufgabe alle 5 s neu auf und nichts kommt voran (Run 18).
     */
    public static long waitAfterAttempt(boolean progressed) {
        return progressed ? RETRY_MS : LIMIT_MS;
    }

    /** 0 weiter, 1 anderer Weg (erstes Haengen), 2 anderes Ziel (ab dem zweiten Haengen). */
    public static int next(long millisWithoutProgress, int failedAttempts) {
        if (!stuck(millisWithoutProgress)) {
            return KEEP;
        }
        return failedAttempts <= 0 ? OTHER_PATH : OTHER_GOAL;
    }
    /**
     * U7.14 (run-39): Er braucht eine Spitzhacke, hat keine, ist unter der Erde und seit einer Minute nicht hoeher
     * gekommen: von Hand nach oben graben, statt weiter einen Weg zu suchen.
     */
    public static boolean digUp(boolean wantsPickaxe, boolean hasPickaxe, boolean underground, long millisNotHigher) {
        return wantsPickaxe && !hasPickaxe && underground && stuck(millisNotHigher);
    }

    /**
     * U7.9: Eine Inventaraenderung zaehlt erst, wenn sie SETTLE_MS lang steht. Run 21: beim Warten vor einem
     * Diamanten flackerte alle ~20 s ein Raw-Gold-Stueck ins Inventar und wieder heraus; jede Flackerei setzte
     * den Anker neu, die Stuck-Kette schwieg, und der Bot stand 7 Minuten still.
     */
    public static boolean settled(String print, String anchorPrint, String pendingPrint, long pendingForMs) {
        return !print.equals(anchorPrint) && print.equals(pendingPrint) && pendingForMs >= SETTLE_MS;
    }
}
