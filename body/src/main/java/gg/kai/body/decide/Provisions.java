package gg.kai.body.decide;

/** U8: Mindestvorrat an Essen je Etappe, in denselben Punkten wie StorageHelper.calculateInventoryFoodScore. */
public final class Provisions {
    public static final int OVERWORLD = 8;
    public static final int NETHER = 16;
    public static final int END = 32;

    private Provisions() {
    }

    /** @return Mindestvorrat fuer diese Dimension; unbekannt oder null zaehlt wie Oberwelt. */
    public static int need(String dimension) {
        if (dimension == null) return OVERWORLD;
        return switch (dimension) {
            case "the_end", "END", "end" -> END;
            case "the_nether", "NETHER", "nether" -> NETHER;
            default -> OVERWORLD;
        };
    }

    /**
     * Vor dem Auftrag erst Essen sammeln? Nicht beim Essen selbst und nicht beim Beschuetzen:
     * wer angegriffen wird, braucht sofort Schutz und keine ausgedehnte Essenssuche.
     */
    public static boolean fillUpFirst(String command, int foodScore, int need) {
        if (command == null) return false;
        if (command.equals("food") || command.startsWith("food ")) return false;
        if (command.startsWith("store ")) return false; // B20.3: erst die Sachen in Sicherheit bringen
        if (command.startsWith("give ")) return false; // B15.4: sonst hebt er hingeworfenes Essen wieder auf
        // B25: ohne Auftrag geht er nicht auf die Jagd, dabei traefe es auch die Tiere der Spieler
        if (command.equals("standby") || command.startsWith("tendfield ") || command.startsWith("felltrees ")) return false;
        if (command.equals("protect") || command.startsWith("protect ")) return false;
        return foodScore < need;
    }
}
