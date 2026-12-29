package gg.kai.body.decide;

/**
 * U12.1: Werkzeug ersetzen, solange es noch nicht gebrochen ist.
 *
 * Run 15: die Diamanthacke brach im Nether; danach fehlten eine Werkbank und Planken, die Staemme lagen
 * ausser Reichweite, und der Bot stand bis zum Stillstands-Limit. Neu: eine Hacke unter 10 % Haltbarkeit
 * bekommt einen Nachfolger, bevor sie bricht - aber nur, wenn das Material dafuer schon beisammen liegt
 * (Diamanten, Stoecke, Werkbank oder 4 Planken), damit daraus keine Holzsammel-Suche an einem Ort ohne
 * erreichbare Staemme wird.
 */
public final class ToolWear {
    /** Unter diesem Anteil der vollen Haltbarkeit gilt ein Werkzeug als fast hin. */
    public static final double REPLACE_BELOW = 0.10;

    /** Uses of a new stone pickaxe (GAME_KNOWLEDGE.md). */
    public static final int STONE_USES = 131;

    private ToolWear() {
    }

    /**
     * U12.3: new stone pickaxes needed before digging starts.
     *
     * @param blocks blocks left to dig that drop only with a pickaxe, and that a stone one can harvest
     * @param usesLeft usable remaining uses of each carried pickaxe; negative counts as 0
     */
    public static int missingStonePickaxes(int blocks, int... usesLeft) {
        int shortBy = blocks;
        for (int uses : usesLeft) shortBy -= Math.max(0, uses);
        return shortBy <= 0 ? 0 : (shortBy + STONE_USES - 1) / STONE_USES;
    }

    /** @param damage bisher genommener Schaden, @param max volle Haltbarkeit (z. B. 1561 bei Diamant) */
    public static boolean wornOut(int damage, int max) {
        if (max <= 0) return false;
        int left = max - damage;
        return left * 10 < max;   // weniger als 10 % (REPLACE_BELOW)
    }

    /**
     * @param worn die getragene Hacke ist unter 10 % Haltbarkeit
     * @param diamonds Diamanten im Inventar
     * @param sticks Stoecke im Inventar
     * @param planks Planken im Inventar (jede Sorte)
     * @param table Werkbank im Inventar oder in Reichweite
     */
    public static boolean replaceNow(boolean worn, int diamonds, int sticks, int planks, boolean table) {
        return worn && diamonds >= 3 && sticks >= 2 && (table || planks >= 4);
    }
}
