package gg.kai.body.decide;

/**
 * U8.5: Zum Braten tut es auch der Ofen - einen Rauchfang erst bauen ist zu teuer.
 *
 * Run 26: mit 5 rohem Rindfleisch und einem Ofen im Inventar wollte er unbedingt einen Rauchfang bauen
 * ("Doing stuff in [smoker] container: cooked_beef x 5" -> "Getting container item" -> [[smoker]] an der
 * Werkbank), blieb 12 Minuten zwischen "Walking to container" und "Receiving output / Quick moving output"
 * stehen und wechselte dazu mit "Getting Fuel" hin und her. Ein Spieler haette den Ofen hingesetzt.
 */
public final class Cooking {
    private Cooking() {
    }

    /**
     * Im Ofen braten statt einen Rauchfang zu bauen? Ja, wenn kein Rauchfang da ist (weder in Reichweite noch
     * im Inventar) und ein Ofen da ist (im Inventar oder in der Welt).
     */
    public static boolean oven(boolean smokerNearby, boolean smokerHeld, boolean ovenAvailable) {
        return ovenAvailable && !smokerNearby && !smokerHeld;
    }
}
