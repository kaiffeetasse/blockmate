package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.container.StoreInContainerTask;
import adris.altoclef.tasks.movement.PickupDroppedItemTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.ItemTarget;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.decide.Homestead;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

/** B25.3, B25.4: eine kleine Arbeit ohne Auftrag. Erst die Arbeit, dann kommt nur das Geerntete in die Truhe daneben. */
public abstract class ChoreTask extends Task {
    /** Laenger haengt er nicht an einem Block. */
    private static final long PATIENCE_MS = 15_000;
    private static final long PICKUP_MS = 20_000;

    protected final BlockPos chest;
    private final Map<Item, Integer> before = new HashMap<>();
    private final Map<BlockPos, Long> since = new HashMap<>();
    private final Set<BlockPos> givenUp = new HashSet<>();
    private long pickupUntil;
    private Task storing;
    private boolean worked;
    private boolean done;
    protected int count;

    protected ChoreTask(BlockPos chest) {
        this.chest = chest;
    }

    /** Der naechste Handgriff. null: die Arbeit ist getan. */
    protected abstract Task work(AltoClef mod);

    /** Was dabei anfaellt. */
    protected abstract List<Item> harvest();

    public int count() {
        return count;
    }

    /** false: an dieser Stelle hat er es lange genug versucht. */
    protected boolean stillTrying(BlockPos pos) {
        if (givenUp.contains(pos)) return false;
        if (System.currentTimeMillis() - since.computeIfAbsent(pos, p -> System.currentTimeMillis()) < PATIENCE_MS) return true;
        givenUp.add(pos);
        return false;
    }

    /** Fuer den naechsten Arbeitsgang an denselben Stellen. */
    protected void freshStart() {
        since.clear();
        givenUp.clear();
        pickupUntil = 0;
    }

    /** Heruntergefallenes aufheben. null: nichts mehr da. */
    protected Task pickup(AltoClef mod) {
        if (pickupUntil == 0) pickupUntil = System.currentTimeMillis() + PICKUP_MS;
        if (System.currentTimeMillis() > pickupUntil) return null;
        for (Item item : harvest()) {
            var drop = mod.getEntityTracker().getClosestItemDrop(d -> Forester.crown(d) == null, item);
            if (drop.isPresent() && drop.get().getBlockPos().isWithinDistance(chest, Homestead.FIELD + 4)) {
                setDebugState("Hebt auf: " + Registries.ITEM.getId(item).getPath());
                return new PickupDroppedItemTask(item, mod.getItemStorage().getItemCount(item) + 1).skipCrowns();
            }
        }
        return null;
    }

    @Override
    protected void onStart() {
        // Nach einem Kampf dazwischen geht es weiter. Nur beim ersten Mal zaehlen, was er schon hatte.
        if (!before.isEmpty()) return;
        for (Item item : harvest()) before.put(item, AltoClef.getInstance().getItemStorage().getItemCount(item));
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (done) return null;
        if (!worked) {
            Task next = work(mod);
            if (next != null) return next;
            worked = true;
        }
        if (storing == null) {
            List<ItemTarget> targets = new ArrayList<>();
            for (Item item : harvest()) {
                int amount = Homestead.store(Registries.ITEM.getId(item).getPath(), before.get(item),
                        mod.getItemStorage().getItemCount(item), StorageHelper.calculateInventoryFoodScore());
                if (amount > 0) targets.add(new ItemTarget(item, amount));
            }
            if (targets.isEmpty() || !ChestGuard.isChest(mod.getWorld(), chest)) {
                done = true;
                return null;
            }
            storing = new StoreInContainerTask(chest, false, targets.toArray(ItemTarget[]::new));
        } else if (storing.isFinished()
                || mod.getItemStorage().getContainerAtPosition(chest).map(c -> c.isFull()).orElse(false)) {
            done = true;
            return null;
        }
        setDebugState("Legt die Ernte in die Truhe");
        return storing;
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return done;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other != null && other.getClass() == getClass() && ((ChoreTask) other).chest.equals(chest);
    }
}
