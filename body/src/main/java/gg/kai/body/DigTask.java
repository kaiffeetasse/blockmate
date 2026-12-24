package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.decide.Lava;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

/** B19.4: eine Liste von Bloecken abbauen, geschuetzte bleiben stehen. */
public class DigTask extends Task {
    private final List<BlockPos> todo;
    private int cleared;
    private boolean done;
    private SealLavaTask digging;
    private BlockPos diggingPos;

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
