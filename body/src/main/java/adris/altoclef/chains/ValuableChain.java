package adris.altoclef.chains;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.construction.compound.ConstructNetherPortalBucketTask;
import adris.altoclef.tasks.construction.compound.ConstructNetherPortalObsidianTask;
import adris.altoclef.tasks.movement.EnterNetherPortalTask;
import adris.altoclef.tasksystem.TaskRunner;
import adris.altoclef.util.Dimension;
import adris.altoclef.util.ItemTarget;
import adris.altoclef.util.helpers.WorldHelper;
import gg.kai.body.SecureValuablesTask;
import gg.kai.body.decide.Valuables;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/**
 * U6.3: Bevor es in den Nether geht, legt er von sich aus die Wertsachen in eine Truhe - einmal, nicht als Schleife.
 * Laeuft nur, wenn er eine Truhe bauen kann (Truhe oder Bretter im Gepaeck).
 */
public class ValuableChain extends SingleTaskChain {
    private static final float PRIORITY = 52;

    private boolean secured;

    public ValuableChain(TaskRunner runner) {
        super(runner);
    }

    @Override
    public String getName() {
        return "Valuable Guard";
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
            if (getCurrentTask() instanceof SecureValuablesTask) secured = true;
            setTask(null);
            return Float.NEGATIVE_INFINITY;
        }

        ItemTarget[] targets = SecureValuablesTask.valuables(mod);
        if (targets.length == 0) {
            secured = false;
            return Float.NEGATIVE_INFINITY;
        }
        UserTaskChain user = mod.getUserTaskChain();
        if (!user.isActive() || user.getCurrentTask() == null || user.isRunningIdleTask()) return Float.NEGATIVE_INFINITY;

        // Ohne Portal in der Naehe haengt am DefaultGoToDimensionTask der Portal-Bau, nicht der EnterNetherPortalTask.
        // U6.5 (Lauf 41): nur auf dem Hinweg. Im Nether suchte er auf dem Heimweg 13 Minuten Baeume fuer eine Truhe.
        boolean risky = WorldHelper.getCurrentDimension() == Dimension.OVERWORLD && user.getCurrentTask().thisOrChildSatisfies(task -> task instanceof EnterNetherPortalTask
                || task instanceof ConstructNetherPortalBucketTask || task instanceof ConstructNetherPortalObsidianTask);
        boolean canStore = mod.getItemStorage().hasItem(net.minecraft.item.Items.CHEST) || hasPlanks(mod);
        if (!Valuables.beforeRiskyTrip(risky, true, canStore, secured)) return Float.NEGATIVE_INFINITY;

        setTask(new SecureValuablesTask(targets));
        return PRIORITY;
    }

    private static boolean hasPlanks(AltoClef mod) {
        for (ItemStack stack : mod.getItemStorage().getItemStacksPlayerInventory(true)) {
            if (stack.isEmpty()) continue;
            if (Registries.ITEM.getId(stack.getItem()).getPath().endsWith("_planks")) return true;
        }
        return false;
    }
}
