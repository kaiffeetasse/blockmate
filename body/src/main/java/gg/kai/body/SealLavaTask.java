package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.decide.Lava;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * U4.3: Einen Block abbauen und das Loch sofort wieder zumachen, wenn Lava an einer Flaeche liegt.
 * Run 28: beim Graben brach er eine Wand zu einer Lavaquelle, die Lava lief in den Gang, er verbrannte.
 * Ohne Block zum Zuschuetten wird gar nicht erst gegraben ({@link Lava#mayDig}).
 */
public class SealLavaTask extends Task {
    /** Laenger als das wartet niemand auf ein zugemachtes Loch. */
    private static final long SEAL_MS = 5_000L;
    private static final long RETRY_MS = 250L;

    private final BlockPos pos;
    private boolean lavaNextTo;
    private boolean mined;
    private boolean finished;
    private long sealStart;
    private long nextTry;

    public SealLavaTask(BlockPos pos) {
        this.pos = pos;
    }

    /** An einer der sechs Flaechen des Blocks liegt Lava. */
    public static boolean lavaNextTo(AltoClef mod, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (mod.getWorld().getBlockState(pos.offset(d)).isOf(Blocks.LAVA)) return true;
        }
        return false;
    }

    @Override
    protected void onStart() {
        AltoClef mod = AltoClef.getInstance();
        lavaNextTo = lavaNextTo(mod, pos);
        mined = false;
        finished = false;
        sealStart = 0;
        nextTry = 0;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (finished) return null;
        if (!mined) {
            if (!mod.getWorld().getBlockState(pos).isAir()) {
                setDebugState("Graben " + pos.toShortString());
                return new DestroyBlockTask(pos);
            }
            mined = true;
            sealStart = System.currentTimeMillis();
        }
        if (!Lava.sealAfterBreak(lavaNextTo, StorageHelper.getNumberOfThrowawayBlocks(mod) > 0)) {
            finished = true;
            return null;
        }
        if (mod.getWorld().getBlockState(pos).isSolidBlock(mod.getWorld(), pos)) {
            finished = true;
            return null;
        }
        long now = System.currentTimeMillis();
        if (now - sealStart > SEAL_MS) {
            finished = true;
            return null;
        }
        if (now >= nextTry) {
            nextTry = now + RETRY_MS;
            setDebugState("Loch neben Lava zumachen " + pos.toShortString());
            Placement.placeAt(mod, pos);
        }
        return null;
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
        return other instanceof SealLavaTask task && task.pos.equals(pos);
    }

    @Override
    protected String toDebugString() {
        return "Dig and seal next to lava";
    }
}
