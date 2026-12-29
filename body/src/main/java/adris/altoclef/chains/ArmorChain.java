package adris.altoclef.chains;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.misc.EquipArmorTask;
import adris.altoclef.tasksystem.TaskRunner;
import adris.altoclef.util.Dimension;
import adris.altoclef.util.helpers.WorldHelper;
import gg.kai.body.decide.Armor;
import java.util.List;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/**
 * U12.2: Legt das bessere Ruestungsteil an, sobald es im Gepaeck liegt - ohne Auftrag, auch im Leerlauf.
 * Entscheidung in decide/Armor, Labortest U12.2; Gold bei Piglins: E7.2.
 */
public class ArmorChain extends SingleTaskChain {
    private static final float PRIORITY = 52;
    private static final long CHECK_MS = 1000L;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

    private long nextCheckMs;

    public ArmorChain(TaskRunner runner) {
        super(runner);
    }

    @Override
    public String getName() {
        return "Armor Guard";
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    protected void onTaskFinish(AltoClef mod) {
    }

    @Override
    public float getPriority() {
        if (!AltoClef.inGame()) return Float.NEGATIVE_INFINITY;
        AltoClef mod = AltoClef.getInstance();
        if (getCurrentTask() != null) {
            if (!getCurrentTask().isFinished()) return PRIORITY;
            setTask(null);
            return Float.NEGATIVE_INFINITY;
        }
        if (mod.getPlayer() == null) return Float.NEGATIVE_INFINITY;
        if (mod.getMobDefenseChain().isDefending()) return Float.NEGATIVE_INFINITY;
        long now = System.currentTimeMillis();
        if (now < nextCheckMs) return Float.NEGATIVE_INFINITY;
        nextCheckMs = now + CHECK_MS;
        Item best = bestUpgrade(mod);
        if (best == null) return Float.NEGATIVE_INFINITY;
        setTask(new EquipArmorTask(best));
        return PRIORITY;
    }

    private static Item bestUpgrade(AltoClef mod) {
        List<ItemStack> bag = mod.getItemStorage().getItemStacksPlayerInventory(true);
        boolean piglins = WorldHelper.getCurrentDimension() == Dimension.NETHER
                || mod.getEntityTracker().entityFound(PiglinEntity.class);
        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            String piece = PIECES[i];
            ItemStack worn = mod.getPlayer().getEquippedStack(slot);
            String wornPath = worn.isEmpty() ? "" : Registries.ITEM.getId(worn.getItem()).getPath();
            Item bestItem = null;
            int bestDefense = Armor.defense(wornPath);
            for (ItemStack stack : bag) {
                if (stack.isEmpty()) continue;
                String path = Registries.ITEM.getId(stack.getItem()).getPath();
                if (Armor.better(piece, wornPath, path, piglins) && Armor.defense(path) > bestDefense) {
                    bestDefense = Armor.defense(path);
                    bestItem = stack.getItem();
                }
            }
            if (bestItem != null) return bestItem;
        }
        return null;
    }
}
