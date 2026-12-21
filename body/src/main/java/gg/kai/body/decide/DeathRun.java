package gg.kai.body.decide;

/**
 * U5.1: Nach dem Tod: lohnt sich der Weg zur Todesstelle?
 *
 * Eigene Regel, keine Vanilla-Regel. Vanilla ist nur: fallen gelassene Items verschwinden nach 5 Minuten
 * (6000 Ticks), und nur in geladenen Chunks. Zu Fuss sind etwa 5 Bloecke in der Sekunde drin, mit Respawn
 * und Suchen also gut 600 Bloecke in der Zeit. Eine andere Dimension (Nether) ist mit Portal und Fussweg
 * nicht in fuenf Minuten zu schaffen.
 */
public final class DeathRun {
    /** Bloecke, die er in der Despawn-Zeit zu Fuss schafft. */
    public static final double REACH = 600;

    private DeathRun() {
    }

    /**
     * @param sameDimension Todesort liegt in der Dimension, in der er wieder aufwacht
     * @param distance      Bloecke bis zur Todesstelle
     * @param valuable      er hatte etwas Wertvolles dabei (Eisen/Diamant-Werkzeug oder -Ruestung usw.)
     */
    public static boolean worthIt(boolean sameDimension, double distance, boolean valuable) {
        return sameDimension && valuable && distance <= REACH;
    }
}
