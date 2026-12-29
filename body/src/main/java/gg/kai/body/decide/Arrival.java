package gg.kai.body.decide;

/**
 * U7.10: Ist er am Ziel, oder sieht das nur der Client so?
 * Beim Ankommen geht eine Anfrage an den Server; erst deren Antwort bestaetigt. Der Server beantwortet sie nach
 * allen frueheren Bewegungen, ein Zuruecksetzen kommt also vorher an. Gezaehlt wird, damit die spaete Antwort
 * auf eine fruehere Ankunft keine spaetere bestaetigt.
 */
public final class Arrival {
    private long sent;
    private long answered;
    private long awaited; // Nummer der Anfrage zu dieser Ankunft, 0 = nicht angekommen

    /** @return true: jetzt eine Anfrage schicken */
    public boolean update(boolean there) {
        if (!there) {
            awaited = 0;
            return false;
        }
        if (awaited != 0) return false;
        awaited = ++sent;
        return true;
    }

    /** Eine Antwort ohne offene Anfrage (Statistik-Bildschirm) zaehlt nicht. */
    public void answer() {
        if (answered < sent) answered++;
    }

    public boolean confirmed() {
        return awaited != 0 && answered >= awaited;
    }
}
