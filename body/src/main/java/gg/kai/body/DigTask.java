package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.TaskCatalogue;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.decide.Lava;
import gg.kai.body.decide.ToolWear;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.util.math.BlockPos;

/** B19.4: eine Liste von Bloecken abbauen, geschuetzte bleiben stehen. */
public class DigTask extends Task {
    /** U12.3: laenger wird nicht auf fehlende Hacken gewartet, danach graebt er mit dem, was er hat. */
    private static final long PICKAXE_MS = 180_000L;
    // shortcut: 3 reichen fuer 393 Steine. "clearstone" kann 5625 finden, 43 Hacken fuellten das Inventar.
    private static final int MOST_PICKAXES = 3;
    private final List<BlockPos> todo;
    private int cleared;
    private boolean done;
    private SealLavaTask digging;
    private BlockPos diggingPos;
    // Beide ueberstehen onStart: nach einer Unterbrechung (Essen, Kampf) nicht von vorn holen.
    private boolean toolsChecked;
    private long pickaxeDeadline;

    public DigTask(List<BlockPos> positions) {
        this.todo = new ArrayList<>(positions);
    }

    public int cleared() {
        return cleared;
    }

    @Override
    protected void onStart() {
        done = false;
        digging = null;
        diggingPos = null;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (done) return null;
        // U4.3: erst wenn der Block weg und das Loch neben Lava wieder zu ist, ist die Stelle fertig.
        if (digging != null) {
            if (!digging.isFinished()) return digging;
            digging = null;
            BlockPos done = diggingPos;
            diggingPos = null;
            if (!todo.isEmpty()) todo.remove(0);
            if (done != null && mod.getWorld().isAir(done)) cleared++;
        }
        for (int i = todo.size() - 1; i >= 0; i--) {
            if (mod.getWorld().isAir(todo.get(i))) {
                todo.remove(i);
                cleared++;
            }
        }
        if (todo.isEmpty()) {
            done = true;
            return null;
        }
        if (!toolsChecked) {
            Task pickaxes = missingPickaxes(mod);
            if (pickaxes != null) return pickaxes;
            toolsChecked = true;
        }
        BlockPos pos = todo.get(0);
        if (!BuildGuard.mayBreak(mod, pos)
                || !Lava.mayDig(SealLavaTask.lavaNextTo(mod, pos), StorageHelper.getNumberOfThrowawayBlocks(mod) > 0)) {
            todo.remove(0);
            return null;
        }
        setDebugState("Graben " + pos.toShortString() + ", noch " + todo.size());
        digging = new SealLavaTask(pos);
        diggingPos = pos;
        return digging;
    }

    /** U12.3: Auftrag fuer die Steinhacken, die fuer die restlichen Bloecke fehlen, sonst null. */
    private Task missingPickaxes(AltoClef mod) {
        // Nur was ohne Hacke nichts fallen laesst und eine Steinhacke schafft (Eisen- und Diamantstufe nicht).
        ItemStack stonePickaxe = new ItemStack(Items.STONE_PICKAXE);
        int blocks = (int) todo.stream().map(mod.getWorld()::getBlockState)
                .filter(state -> state.isToolRequired() && stonePickaxe.isSuitableFor(state)).count();
        PlayerInventory inventory = mod.getPlayer().getInventory();
        boolean diamond = mod.getItemStorage().hasItem(Items.DIAMOND_PICKAXE);
        List<Integer> uses = new ArrayList<>();
        int stone = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!(stack.getItem() instanceof PickaxeItem)) continue;
            int left = stack.getMaxDamage() - stack.getDamage();
            // Die letzten 30 einer Eisenhacke nimmt er nicht fuer Stein (StorageHelper.shouldSaveStack).
            if (stack.isOf(Items.IRON_PICKAXE) && !diamond) left -= 30;
            if (stack.isOf(Items.STONE_PICKAXE)) stone++;
            uses.add(left);
        }
        int missing = Math.min(MOST_PICKAXES - stone,
                ToolWear.missingStonePickaxes(blocks, uses.stream().mapToInt(Integer::intValue).toArray()));
        if (missing <= 0) return null;
        if (pickaxeDeadline == 0) pickaxeDeadline = System.currentTimeMillis() + PICKAXE_MS;
        if (System.currentTimeMillis() > pickaxeDeadline) return null;
        setDebugState("Erst " + missing + " Steinhacke(n) holen");
        // shortcut: was Baritone auf dem Weg abbaut, zaehlt nicht mit; Reserve dafuer, falls das knapp wird.
        return TaskCatalogue.getItemTask(Items.STONE_PICKAXE, stone + missing);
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
        return other instanceof DigTask;
    }

    @Override
    protected String toDebugString() {
        return "Dig blocks";
    }
}
