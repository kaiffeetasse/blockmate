package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;
import baritone.api.pathing.goals.GoalBlock;
import baritone.api.process.ICustomGoalProcess;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/**
 * U7.14 (run-39): ohne Spitzhacke tief im Fels. Stein von Hand ist so teuer, dass die Wegsuche zur Oberflaeche nach
 * 2 s ohne Weg endet. Ein Zielblock direkt ueber ihm ist sofort gefunden, also Stufe fuer Stufe. Baritone graebt,
 * setzt Bloecke unter ihn und macht Lava und Wasser nicht auf; ist eine Stufe versperrt, geht es schraeg daneben weiter.
 */
public class DigUpTask extends Task {
    /** Eine Stufe von Hand dauert bis etwa 25 s (drei Bloecke Stein). Danach die naechste Richtung. */
    private static final long STEP_MS = 30_000L;
    /** Schnell aufgeben, wenn Baritone gar nicht erst loslaeuft. */
    private static final long NO_PATH_MS = 3_000L;
    private static final int[][] SIDES = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {2, 0}, {0, 2}, {-2, 0}, {0, -2}};

    private BlockPos goal;
    private int side;
    private long stepSince;
    private long pathingAt;
    private boolean finished;

    /**
     * Unter der Erde: ueber ihm ist noch fester Boden, Baeume zaehlen nicht. Nur in der Oberwelt gibt es ein Oben.
     * Block fuer Block, denn MOTION_BLOCKING_NO_LEAVES bekommt der Client nie vom Server: der Wert dort ist Zufall.
     */
    public static boolean underground(AltoClef mod) {
        World world = mod.getWorld();
        if (world.getRegistryKey() != World.OVERWORLD) return false;
        BlockPos pos = mod.getPlayer().getBlockPos();
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ());
        for (BlockPos above = pos.up(2); above.getY() < top; above = above.up()) {
            BlockState state = world.getBlockState(above);
            if (state.blocksMovement() && !state.isIn(BlockTags.LEAVES) && !state.isIn(BlockTags.LOGS)) return true;
        }
        return false;
    }

    @Override
    protected void onStart() {
        goal = null;
        side = 0;
        finished = false;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        ICustomGoalProcess baritone = mod.getClientBaritone().getCustomGoalProcess();
        BlockPos pos = mod.getPlayer().getBlockPos();
        long now = System.currentTimeMillis();
        if (goal != null && pos.getY() >= goal.getY() && mod.getPlayer().isOnGround()) {
            goal = null;
            side = 0;
        }
        if (!underground(mod)) {
            mod.getBlockScanner().forgetUnreachable();
            finished = true;
            return null;
        }
        if (mod.getClientBaritone().getPathingBehavior().isPathing() || mod.getFoodChain().needsToEat()) pathingAt = now;
        if (goal != null && (now - pathingAt > NO_PATH_MS || now - stepSince > STEP_MS)) {
            goal = null;
            if (++side >= SIDES.length) {
                finished = true;
                return null;
            }
        }
        if (goal == null) {
            goal = pos.add(SIDES[side][0], 1, SIDES[side][1]);
            stepSince = pathingAt = now;
            baritone.setGoalAndPath(new GoalBlock(goal));
        }
        if (!baritone.isActive()) baritone.setGoalAndPath(new GoalBlock(goal));
        setDebugState("Graebt sich hoch zu " + goal.toShortString());
        return null;
    }

    @Override
    protected void onStop(Task interruptTask) {
        AltoClef.getInstance().getClientBaritone().getPathingBehavior().forceCancel();
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof DigUpTask;
    }

    @Override
    protected String toDebugString() {
        return "Digging up without a pickaxe";
    }
}
