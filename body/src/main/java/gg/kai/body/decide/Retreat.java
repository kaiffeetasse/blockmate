package gg.kai.body.decide;

/** U2.1: Wann zieht er sich zurueck? Nach Leben, Gegnern in der Naehe und Essen. */
public final class Retreat {
    /** Bis hierhin gilt der Bot als verletzt, das sind fuenf Herzen. */
    public static final float LOW = 10;
    /** Ab hier gilt ein Gegner als nah genug, um ernst zu sein. */
    public static final double NEAR = 8;
    /** Ab hier ist genug Abstand zum Mauern (wie RetreatTask.SAFE). */
    public static final double SAFE = 16;
    /** U2.7: Weiter weg zaehlt keiner mehr. Muss kleiner sein als die Strecke, die er flieht (24). */
    public static final double FAR = 20;
    /** So nah ist ein Gegner schon am Koerper: Mauern statt weiterlaufen. */
    public static final double ON_TOP = 4;
    /** Ab so vielen Gegnern in der Naehe zaehlt Uebermacht statt der normalen fuenf Herzen. */
    public static final int SWARM = 3;
    /** Bei Uebermacht zieht er sich schon ab sieben Herzen zurueck. */
    public static final float SWARM_HEALTH = 14;
    /** Nach so langer Flucht ohne Abstand wird sofort eingemauert. */
    public static final long FLEE_MS = 8_000L;

    private Retreat() {
    }

    /**
     * @param health  Leben, 0 bis 20
     * @param enemies Gegner in der Naehe
     * @param hasFood er hat Essen dabei und kann sich damit heilen
     */
    public static boolean now(float health, int enemies, boolean hasFood) {
        if (enemies <= 0) return false;
        // U2.1: Bei Uebermacht frueher zurueck. Run 19: Bastion, Hoglin + Brute + Piglins, 20 -> 0 in 14 s;
        // ab fuenf Herzen war es zu spaet fuer eine Mauer.
        if (enemies >= SWARM && health <= SWARM_HEALTH) return true;
        if (health > LOW) return false;
        if (health <= 6) return true;          // drei Herzen: egal, was dabei ist
        if (!hasFood) return true;             // ohne Essen wird das nichts mehr
        return enemies >= 2;                   // mit Essen bleibt er bei einem Gegner
    }

    /**
     * U2.4: Brennen zaehlt als ein Gegner mehr. Run 22/25: im Nether bei 13-17 hp weitergekaempft, waehrend
     * Blaze-Feuerkugeln jeweils 5 s Brennen nachlegten (1 hp/s, 20 -> 0 in ~10 s); der Rueckzug kam erst bei
     * 10 hp, als es zu spaet war. Ohne Gegner aendert Brennen nichts.
     */
    public static boolean now(float health, int enemies, boolean hasFood, boolean burning) {
        return now(health, burning && enemies >= 1 ? enemies + 1 : enemies, hasFood);
    }

    /**
     * U2.2: Wann sofort an Ort und Stelle eingemauert wird, statt weiter wegzulaufen.
     * Ein Schwarm holt ihn sonst ein (Run 10: Zombified Piglins); auch mit wenig Leben
     * und nach zu langer Flucht ohne Abstand ist Mauern besser als Sterben.
     */
    public static boolean wallNow(float health, double nearest, long fleeingMs) {
        if (nearest > SAFE) return false;              // schon sicher weg
        if (nearest <= ON_TOP) return true;            // Gegner klebt schon am Koerper
        if (health <= 6 && fleeingMs >= 2_000L) return true;
        return fleeingMs >= FLEE_MS;                   // Flucht bringt keinen Abstand
    }

    /** U2.6: So hoch ueber ihnen trifft ihn kein Zombie und kein Piglin mehr. */
    public static final int HEIGHT = 3;

    /** U2.6: So viele besiegt er am Boden nicht sicher, auch nicht mit vollem Leben. */
    public static boolean crowd(int melee) {
        return melee >= 8;
    }

    /**
     * U2.6: Im Nahkampf-Schwarm hoch statt mauern. In einer Mauer bleibt ein Loch, wo einer von ihnen steht.
     *
     * @param melee  Gegner in der Naehe, die nur am Boden zuschlagen
     * @param others Gegner in der Naehe, die schiessen, klettern oder springen
     * @param room   freie Bloecke ab den Fuessen nach oben
     */
    public static boolean up(int melee, int others, int blocks, int room) {
        return melee >= SWARM && others == 0 && blocks > HEIGHT && room >= HEIGHT + 2;
    }

    /**
     * U2.2: Geheilt baut er die Mauer ab. Trifft ihn dabei wieder jemand, ist dieser Rueckzug vorbei und er entscheidet
     * neu (essen oder wieder weg). Sonst graebt er weiter, bis er tot ist, trotz Essen im Inventar.
     */
    public static boolean startOver(float health, int enemies) {
        return enemies > 0 && health <= LOW;
    }
}
