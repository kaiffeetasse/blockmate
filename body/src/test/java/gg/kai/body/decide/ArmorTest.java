package gg.kai.body.decide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** U12.2: immer die beste Ruestung tragen - Verteidigungspunkte je Teil (Minecraft 1.21.1). */
class ArmorTest {
    @Test
    void defensePointsPerPiece() {
        assertEquals(1, Armor.defense("leather_helmet"));
        assertEquals(3, Armor.defense("leather_chestplate"));
        assertEquals(2, Armor.defense("leather_leggings"));
        assertEquals(1, Armor.defense("leather_boots"));
        assertEquals(2, Armor.defense("golden_helmet"));
        assertEquals(5, Armor.defense("golden_chestplate"));
        assertEquals(3, Armor.defense("golden_leggings"));
        assertEquals(1, Armor.defense("golden_boots"));
        assertEquals(2, Armor.defense("chainmail_helmet"));
        assertEquals(5, Armor.defense("chainmail_chestplate"));
        assertEquals(4, Armor.defense("chainmail_leggings"));
        assertEquals(1, Armor.defense("chainmail_boots"));
        assertEquals(2, Armor.defense("iron_helmet"));
        assertEquals(6, Armor.defense("iron_chestplate"));
        assertEquals(5, Armor.defense("iron_leggings"));
        assertEquals(2, Armor.defense("iron_boots"));
        assertEquals(3, Armor.defense("diamond_helmet"));
        assertEquals(8, Armor.defense("diamond_chestplate"));
        assertEquals(6, Armor.defense("diamond_leggings"));
        assertEquals(3, Armor.defense("diamond_boots"));
        assertEquals(3, Armor.defense("netherite_helmet"));
        assertEquals(8, Armor.defense("netherite_chestplate"));
        assertEquals(6, Armor.defense("netherite_leggings"));
        assertEquals(3, Armor.defense("netherite_boots"));
        assertEquals(2, Armor.defense("turtle_helmet"));
        assertEquals(0, Armor.defense("elytra"));
        assertEquals(0, Armor.defense("iron_sword"));
        assertEquals(0, Armor.defense("bread"));
        assertEquals(0, Armor.defense(null));
    }

    @Test
    void betterPieceForTheSameSlot() {
        assertTrue(Armor.better("chestplate", "leather_chestplate", "iron_chestplate"));
        assertTrue(Armor.better("chestplate", "iron_chestplate", "diamond_chestplate"));
        assertTrue(Armor.better("helmet", "golden_helmet", "diamond_helmet"));
        assertTrue(Armor.better("helmet", "", "iron_helmet"));
        assertTrue(Armor.better("boots", null, "leather_boots"));
        assertFalse(Armor.better("helmet", "golden_helmet", "iron_helmet"));   // beide 2
        assertFalse(Armor.better("chestplate", "diamond_chestplate", "iron_chestplate"));
        assertFalse(Armor.better("chestplate", "iron_chestplate", "iron_chestplate"));
        assertFalse(Armor.better("boots", "diamond_boots", "netherite_boots"));
        assertFalse(Armor.better("helmet", "leather_helmet", "iron_boots"));
        assertFalse(Armor.better("chestplate", "iron_chestplate", "diamond_helmet"));
        assertFalse(Armor.better("chestplate", "elytra", "diamond_chestplate"));
        assertFalse(Armor.better("chestplate", "iron_chestplate", "bread"));
        assertFalse(Armor.better("chestplate", "iron_chestplate", null));
        assertFalse(Armor.better("helmet", "", "diamond_leggings"));
    }

    @Test
    void goldStaysOnWherePiglinsAre() {   // E7.2
        assertFalse(Armor.better("boots", "golden_boots", "iron_boots", true));
        assertFalse(Armor.better("helmet", "golden_helmet", "diamond_helmet", true));
        assertTrue(Armor.better("boots", "golden_boots", "iron_boots", false));
        assertTrue(Armor.better("boots", "leather_boots", "iron_boots", true));
        assertTrue(Armor.better("boots", "", "iron_boots", true));
    }
}
