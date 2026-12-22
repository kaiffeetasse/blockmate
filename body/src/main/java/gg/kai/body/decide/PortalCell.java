package gg.kai.body.decide;

/**
 * U7.7: Welche Zelle eines Nether-Portals ist ein Ziel, das man auch erreichen kann?
 *
 * Ein Portal ist zwei Bloecke hoch. Als Ziel fuer "Getting to block" taugt nur die untere Zelle: man
 * steht in ihr auf dem Rahmen. Die obere Zelle haengt ueber der unteren, man kann nicht in sie
 * hineinlaufen. Run 17 endete so: nach E7 sollte es zurueck in den Overworld gehen, das Ziel war
 * (-2, 34, 1) - die obere Zelle, zwei Bloecke ueber dem Bot auf y=32; er kam nie hin, 35 Mal
 * "stuck", dann Stillstand.
 */
public final class PortalCell {
    private PortalCell() {
    }

    /**
     * @param isPortal Zelle ist Portal
     * @param belowSolid Zelle darunter ist fester Boden (Rahmen)
     * @param belowPortal Zelle darunter ist selbst Portal
     */
    public static boolean enterable(boolean isPortal, boolean belowSolid, boolean belowPortal) {
        return isPortal && !belowPortal && belowSolid;
    }
}
