package gg.kai.body.decide;

import java.util.List;

/** B25.1 (Labor B25.3, B25.4): Was darf er ohne Auftrag anfassen? Nur was eindeutig ein Feld oder eine Baumfarm mit Truhe ist. */
public final class Homestead {
    /** So weit um die Truhe herum gehoeren Beete und Baeume dazu. */
    public static final int FIELD = 10;
    /** Eine Truhe, die niemand freigegeben hat, muss direkt danebenstehen. */
    public static final int BESIDE = 4;
    /** Ein einzelner Baum neben einer Truhe ist Zierde, keine Farm. */
    public static final int FARM = 3;
    /** Hoehere Baeume erreicht er nicht vom Boden. */
    public static final int TALLEST = 7;
    private static final int LEAVES = 4;
    private static final int FOOD = 16;
    private static final int SEEDS = 32;
    private static final int SNACK = 8;
    private static final int SAPLINGS = 8;

    private Homestead() {
    }

    /**
     * Darf er die Ernte in diese Truhe legen? Er legt nur hinein und nimmt nie etwas heraus.
     * @param ours      selbst gesetzt oder freigegeben
     * @param inHouse   Schutzgebiet, oder Bretter, Glas, Tueren, Betten daneben
     * @param distance  Bloecke bis zum naechsten Beet oder Baum
     */
    public static boolean mayStore(boolean ours, boolean inHouse, double distance) {
        if (ours) return distance <= FIELD;
        return !inHouse && distance <= BESIDE;
    }

    /**
     * Ein gewachsener, kleiner Baum? Ein Holzpfeiler hat kein Laub, gesetztes Laub verwelkt nicht.
     * @param leaves gewachsenes Laub an den Staemmen
     * @param built  Gebautes direkt daneben
     */
    public static boolean tree(boolean onSoil, int height, int leaves, boolean built) {
        return onSoil && !built && height >= 2 && height <= TALLEST && leaves >= LEAVES;
    }

    public static boolean treeFarm(int trees) {
        return trees >= FARM;
    }

    /** Was in ein leeres Beet kommt: was dort stand, sonst was daneben waechst, sonst was er dabei hat. null: nichts. */
    public static String sow(String before, String beside, List<String> carried) {
        if (before != null && carried.contains(before)) return before;
        if (beside != null) return carried.contains(beside) ? beside : null;
        return before == null && !carried.isEmpty() ? carried.get(0) : null;
    }

    /**
     * Wie viel von der Ernte kommt in die Truhe? Nie mehr, als bei der Arbeit dazukam: den Rest hat ihm jemand gegeben.
     * @param food Essensvorrat in Punkten. Ist er knapp, behaelt er ein paar Karotten oder Kartoffeln
     */
    public static int store(String item, int before, int now, int food) {
        int keep = item.endsWith("_seeds") ? SEEDS : item.endsWith("_sapling") || item.equals("mangrove_propagule") ? SAPLINGS
                : (item.equals("carrot") || item.equals("potato")) && food < FOOD ? SNACK : 0;
        return Math.max(0, Math.min(now - before, now - keep));
    }
}
