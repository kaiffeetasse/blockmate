package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** U6.1: was bleibt in der Truhe, was kommt mit? */
class ValuablesTest {
    @Test
    @DisplayName("Augen, Perlen, Blaze, Diamanten und Obsidian bleiben in der Truhe")
    void valuablesStay() {
        assertTrue(Valuables.goesToChest("ender_eye"));
        assertTrue(Valuables.goesToChest("ender_pearl"));
        assertTrue(Valuables.goesToChest("blaze_rod"));
        assertTrue(Valuables.goesToChest("diamond"));
        assertTrue(Valuables.goesToChest("obsidian"));
        assertTrue(Valuables.goesToChest("diamond_pickaxe"), "die gute Hacke bleibt, die eiserne kommt mit");
    }

    @Test
    @DisplayName("Essen, Fackeln, Wasser und eisernes Werkzeug kommen mit")
    void travelGearComesAlong() {
        assertTrue(Valuables.comesAlong("cooked_beef"));
        assertTrue(Valuables.comesAlong("torch"));
        assertTrue(Valuables.comesAlong("water_bucket"));
        assertTrue(Valuables.comesAlong("iron_pickaxe"));
        assertFalse(Valuables.goesToChest("cooked_beef"));
        assertFalse(Valuables.goesToChest("torch"));
        assertFalse(Valuables.goesToChest("water_bucket"));
        assertFalse(Valuables.goesToChest("iron_pickaxe"));
        assertFalse(Valuables.goesToChest("stick"), "wertlos: bleibt, wo es ist");
    }

    @Test
    @DisplayName("U6.4: die einzige Hacke und das einzige Schwert kommen mit (Lauf 39)")
    void onlyToolComesAlong() {
        assertFalse(Valuables.goesToChest("diamond_pickaxe", Set.of("diamond_pickaxe", "diamond", "stone_pickaxe")));
        assertFalse(Valuables.goesToChest("diamond_sword", Set.of("diamond_sword", "iron_pickaxe")));
        assertTrue(Valuables.goesToChest("diamond_pickaxe", Set.of("diamond_pickaxe", "iron_pickaxe")), "die eiserne reicht");
        assertTrue(Valuables.goesToChest("diamond", Set.of("diamond", "diamond_pickaxe")));
        assertFalse(Valuables.goesToChest("cooked_beef", Set.of("cooked_beef")));
    }

    @Test
    @DisplayName("vor dem Nether sichert er von sich aus, aber nur einmal und nur mit Truhe")
    void securesBeforeARiskyTrip() {
        assertTrue(Valuables.beforeRiskyTrip(true, true, true, false));
        assertFalse(Valuables.beforeRiskyTrip(false, true, true, false), "kein Risiko, kein Umweg");
        assertFalse(Valuables.beforeRiskyTrip(true, false, true, false), "nichts Wertvolles dabei");
        assertFalse(Valuables.beforeRiskyTrip(true, true, false, false), "ohne Truhe oder Bretter geht es nicht");
        assertFalse(Valuables.beforeRiskyTrip(true, true, true, true), "schon gesichert");
    }
}
