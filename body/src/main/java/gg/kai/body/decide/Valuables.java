package gg.kai.body.decide;

import java.util.Set;

/**
 * U6: Vor einer gefaehrlichen Reise bleibt Wertvolles in einer Truhe. Lauf 1: 14 Augen von Ender in Lava
 * verloren. Was bleibt in der Truhe, was kommt mit? (Nur Item-Namen, damit ohne Minecraft testbar.)
 */
public final class Valuables {
    private static final Set<String> STAY = Set.of("ender_eye", "ender_pearl", "blaze_rod", "blaze_powder",
            "diamond", "emerald", "ancient_debris", "netherite_scrap", "netherite_ingot", "diamond_pickaxe",
            "diamond_axe", "diamond_sword", "golden_apple", "enchanted_golden_apple", "dragon_egg", "obsidian");
    private static final Set<String> ALONG = Set.of("water_bucket", "bucket", "flint_and_steel", "torch",
            "cobblestone", "dirt", "iron_pickaxe", "iron_sword", "iron_axe", "iron_shovel", "bow", "arrow",
            "bread", "cooked_beef");

    private Valuables() {
    }

    /** Bleibt in der Truhe: schwer zu bekommen und beim Tod weg. */
    public static boolean staysInChest(String itemPath) {
        return itemPath != null && STAY.contains(itemPath);
    }

    /** Kommt mit: was er auf der Reise selbst braucht. */
    public static boolean comesAlong(String itemPath) {
        return itemPath != null && ALONG.contains(itemPath);
    }

    /** Geht in die Truhe: wertvoll und nicht fuer die Reise selbst noetig. */
    public static boolean goesToChest(String itemPath) {
        return staysInChest(itemPath) && !comesAlong(itemPath);
    }

    /** U6.4 (Lauf 39): Ein Diamantwerkzeug bleibt nur zurueck, wenn das gleiche aus Eisen im Gepaeck ist. */
    public static boolean goesToChest(String itemPath, Set<String> bag) {
        return goesToChest(itemPath)
                && (!itemPath.startsWith("diamond_") || bag.contains(itemPath.replace("diamond_", "iron_")));
    }

    /** U6.3: vor einer gefaehrlichen Reise von sich aus sichern - nicht, wenn schon gesichert oder nichts da ist. */
    public static boolean beforeRiskyTrip(boolean riskyTrip, boolean hasValuables, boolean canStore, boolean alreadySecured) {
        return riskyTrip && hasValuables && canStore && !alreadySecured;
    }
}
