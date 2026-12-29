package gg.kai.body.decide;

/**
 * U12.2: immer die beste Ruestung tragen. Verteidigungspunkte je Teil nach Minecraft 1.21.1
 * (docs/GAME_KNOWLEDGE.md): Leder 1/3/2/1, Gold 2/5/3/1, Kettenhemd 2/5/4/1, Eisen 2/6/5/2,
 * Diamant und Netherite 3/8/6/3, Schildkroetenhelm 2. Ein Elytra bleibt an, es fliegt.
 */
public final class Armor {
    private Armor() {
    }

    private static final int[] LEATHER = {1, 3, 2, 1};
    private static final int[] GOLDEN = {2, 5, 3, 1};
    private static final int[] CHAINMAIL = {2, 5, 4, 1};
    private static final int[] IRON = {2, 6, 5, 2};
    private static final int[] DIAMOND = {3, 8, 6, 3};

    public static int defense(String itemPath) {
        if (itemPath == null) return 0;
        String piece = Gear.piece(itemPath);
        int slot = slot(piece);
        if (slot < 0) return 0;
        int cut = itemPath.lastIndexOf('_');
        String material = cut > 0 ? itemPath.substring(0, cut) : "";
        if (material.equals("turtle")) return 2;
        int[] row = switch (material) {
            case "leather" -> LEATHER;
            case "golden" -> GOLDEN;
            case "chainmail" -> CHAINMAIL;
            case "iron" -> IRON;
            case "diamond", "netherite" -> DIAMOND;
            default -> null;
        };
        return row == null ? 0 : row[slot];
    }

    /** Darf der Kandidat das getragene Teil im Fach "slot" ersetzen? Nur gleiches Fach und mehr Verteidigung. */
    public static boolean better(String slot, String worn, String candidate) {
        if (candidate == null || defense(candidate) == 0) return false;
        if ("elytra".equals(worn)) return false;
        if (!slot.equals(Gear.piece(candidate))) return false;
        if (worn != null && !worn.isEmpty() && !slot.equals(Gear.piece(worn))) return false;
        return defense(candidate) > defense(worn);
    }

    /** E7.2: wo Piglins sind, bleibt ein getragenes Goldteil an, sonst greifen sie an. */
    public static boolean better(String slot, String worn, String candidate, boolean piglins) {
        boolean goldOff = worn != null && worn.startsWith("golden_") && !String.valueOf(candidate).startsWith("golden_");
        return !(piglins && goldOff) && better(slot, worn, candidate);
    }

    private static int slot(String piece) {
        return switch (piece) {
            case "helmet" -> 0;
            case "chestplate" -> 1;
            case "leggings" -> 2;
            case "boots" -> 3;
            default -> -1;
        };
    }
}
