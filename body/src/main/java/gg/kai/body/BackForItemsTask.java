package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.movement.GetToBlockTask;
import adris.altoclef.tasks.movement.GetToEntityTask;
import adris.altoclef.tasksystem.Task;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * U5.2: zur Todesstelle laufen und die Sachen wieder aufheben.
 *
 * Fallen gelassene Items liegen verstreut um die Stelle (bis gut einen Block daneben); nur dazustehen
 * reicht nicht, deshalb laeuft er die einzelnen Haufen ab. Keine mehr da: kurz warten und fertig.
 */
public final class BackForItemsTask extends Task {
    private static final double THERE = 1.5;
    private static final double NEAR = 6.0;
    private static final int PICKUP_TICKS = 20;

    private final BlockPos target;
    private int waited;

    public BackForItemsTask(BlockPos target) {
        this.target = target;
    }

    @Override
    protected void onStart() {
        waited = 0;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (mod.getPlayer() == null) {
            return null;
        }
        Vec3d spot = Vec3d.ofBottomCenter(target);
        ItemEntity drop = nearestDrop(mod, spot);
        if (drop != null) {
            waited = 0;
            setDebugState("Picking up what is lying at the death spot");
            return new GetToEntityTask(drop, 0.4);
        }
        if (mod.getPlayer().getPos().distanceTo(spot) >= THERE) {
            waited = 0;
            setDebugState("Walking back to the death spot");
            return new GetToBlockTask(target);
        }
        setDebugState("Nothing left at the death spot");
        waited++;
        return null;
    }

    private static ItemEntity nearestDrop(AltoClef mod, Vec3d spot) {
        ItemEntity best = null;
        double bestDistance = NEAR;
        for (ItemEntity item : mod.getEntityTracker().getTrackedEntities(ItemEntity.class)) {
            if (!item.isAlive()) {
                continue;
            }
            double distance = item.getPos().distanceTo(spot);
            if (distance < bestDistance) {
                best = item;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return waited > PICKUP_TICKS;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof BackForItemsTask task && task.target.equals(target);
    }

    @Override
    protected String toDebugString() {
        return "Going back for the items at the death spot";
    }
}
