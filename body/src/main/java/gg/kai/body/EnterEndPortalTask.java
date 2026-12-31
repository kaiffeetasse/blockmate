package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.DoToClosestBlockTask;
import adris.altoclef.tasks.InteractWithBlockTask;
import adris.altoclef.tasks.movement.GetToBlockTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.Dimension;
import adris.altoclef.util.helpers.WorldHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.EndPortalFrameBlock;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

/**
 * E8.3: Die zwoelf Rahmen des Endportals mit Enderaugen fuellen und durch das Portal in das End gehen.
 */
public class EnterEndPortalTask extends Task {

    private static boolean filled(AltoClef mod, BlockPos pos) {
        if (!mod.getChunkTracker().isChunkLoaded(pos)) return false;
        BlockState state = mod.getWorld().getBlockState(pos);
        return state.getBlock() == Blocks.END_PORTAL_FRAME && state.get(EndPortalFrameBlock.EYE);
    }

    @Override
    protected void onStart() {
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (!mod.getBlockScanner().anyFound(Blocks.END_PORTAL_FRAME) && !mod.getBlockScanner().anyFound(Blocks.END_PORTAL)) {
            setDebugState("Looking for the end portal");
            return null;
        }
        if (mod.getBlockScanner().anyFound(pos -> !filled(mod, pos), Blocks.END_PORTAL_FRAME)) {
            setDebugState("Filling the end portal frames");
            return new DoToClosestBlockTask(blockPos -> new InteractWithBlockTask(Items.ENDER_EYE, blockPos),
                    blockPos -> !filled(mod, blockPos), Blocks.END_PORTAL_FRAME);
        }
        // Alle Rahmen sind gefuellt, das Portal steht: Baritone darf auf den Portalblock treten.
        mod.getExtraBaritoneSettings().canWalkOnEndPortal(true);
        setDebugState("Walking through the end portal");
        return new DoToClosestBlockTask(blockPos -> new GetToBlockTask(blockPos.up()), Blocks.END_PORTAL);
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return WorldHelper.getCurrentDimension() == Dimension.END;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof EnterEndPortalTask;
    }

    @Override
    protected String toDebugString() {
        return "Entering the end portal";
    }
}
