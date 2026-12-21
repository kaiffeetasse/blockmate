package gg.kai.body;

import java.util.LinkedHashMap;
import java.util.Map;

/** B4.4: was der Mensch in den Einstellungen an- und ausschaltet. Das Gehirn schickt es nach jedem Start (POST /verhalten). */
public final class Behaviour {
    /** Ein angefangener Baum wird ganz gefaellt. */
    public static volatile boolean wholeTrees = true;
    /** Laub fuer Setzlinge brechen. Aus: warten, bis das Laub von selbst zerfaellt. */
    public static volatile boolean leaves = true;

    private Behaviour() {
    }

    public static Map<String, Object> view() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("ganze_baeume", wholeTrees);
        view.put("laub", leaves);
        return view;
    }

    /** Unbekanntes bleibt, wie es ist. */
    public static void set(String name, boolean on) {
        switch (name) {
            case "ganze_baeume" -> wholeTrees = on;
            case "laub" -> leaves = on;
            default -> { }
        }
    }
}
