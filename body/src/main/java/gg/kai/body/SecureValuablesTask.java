package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.ItemTarget;
import gg.kai.body.decide.Valuables;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/**
 * U6 (U6.2, U6.3, U6.4): Wertvolles in die Truhe legen, bevor es auf eine gefaehrliche Reise geht. Jede Art nacheinander
 * ueber StoreNearbyTask (eigene Truhe, sonst eine neue), die letzte Stelle merkt der Task sich.
 */
public class SecureValuablesTask extends Task {
    private final Deque<ItemTarget> todo;
    private StoreNearbyTask current;
    private ItemTarget done;
    private boolean finished;
    private final List<ItemTarget> stored = new ArrayList<>();

    public SecureValuablesTask(ItemTarget[] targets) {
        this.todo = new ArrayDeque<>(List.of(targets));
    }

    /** Was aus dem Inventar in die Truhe geht (decide/Valuables). */
    public static ItemTarget[] valuables(AltoClef mod) {
        Map<String, Item> bag = new LinkedHashMap<>();
        for (ItemStack stack : mod.getItemStorage().getItemStacksPlayerInventory(true)) {
            if (!stack.isEmpty()) bag.put(Registries.ITEM.getId(stack.getItem()).getPath(), stack.getItem());
        }
        List<ItemTarget> found = new ArrayList<>();
        bag.forEach((path, item) -> {
            if (Valuables.goesToChest(path, bag.keySet())) {
                found.add(new ItemTarget(item, mod.getItemStorage().getItemCount(item)));
            }
        });
        return found.toArray(ItemTarget[]::new);
    }

    @Override
    protected void onStart() {
        finished = false;
        current = null;
        done = null;
    }

    @Override
    protected Task onTick() {
        if (finished) return null;
        if (current != null) {
            if (!current.isFinished()) return current;
            current.remember();
            if (done != null) stored.add(done);
            current = null;
            done = null;
        }
        if (todo.isEmpty()) {
            finished = true;
            return null;
        }
        done = todo.pop();
        current = new StoreNearbyTask(done);
        setDebugState("Wertsachen in die Truhe: " + done);
        return current;
    }

    public List<ItemTarget> stored() {
        return stored;
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof SecureValuablesTask;
    }

    @Override
    protected String toDebugString() {
        return "Secure valuables in a chest";
    }
}
