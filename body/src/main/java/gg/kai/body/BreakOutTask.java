package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import baritone.api.utils.Rotation;
import baritone.api.utils.input.Input;
import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * U7.2: Aus einem umschlossenen Platz ausbrechen.
 *
 * Sucht eine Himmelsrichtung, in der auf Fuss- und Kopfhoehe ein abbaubarer Block steht
 * und dahinter Luft ist, baut beide Bloecke ab und geht dann hinaus. Wird von StuckChain
 * als "anderer Weg" (bzw. anderes Ziel bei anderer Richtung) benutzt, wenn 60 s lang
 * kein Fortschritt war.
 */
public class BreakOutTask extends Task {

    private static final long MAX_MS = 12_000L;

    private final int offset;
    private BlockPos start;
    private Direction dir;
    private final List<BlockPos> targets = new ArrayList<>();
    private int index;
    private boolean walking;
    private boolean finished;
    private long since;

    public BreakOutTask() {
        this(0);
    }

    public BreakOutTask(int offset) {
        this.offset = offset;
    }

    private boolean breakable(AltoClef mod, BlockPos pos) {
        BlockState state = mod.getWorld().getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty() && state.getHardness(mod.getWorld(), pos) >= 0;
    }

    /**
     * U7.3: draussen muss Boden sein. In run-11 brach er auf einer Netherfestung zur Seite aus und fiel 23 Bloecke tief.
     * Hoechstens zwei Bloecke tiefer, und keine Lava.
     */
    private static boolean safeExit(AltoClef mod, BlockPos exit) {
        for (int down = 1; down <= 3; down++) {
            BlockState below = mod.getWorld().getBlockState(exit.down(down));
            if (!below.getFluidState().isEmpty() || below.isOf(net.minecraft.block.Blocks.FIRE)
                    || below.isOf(net.minecraft.block.Blocks.MAGMA_BLOCK)) return false;
            if (below.isSolidBlock(mod.getWorld(), exit.down(down))) return true;
        }
        return false;
    }

    /** U7.15: gibt es hier ueberhaupt eine Wand, durch die er hinaus kann? */
    public static boolean possible(AltoClef mod) {
        BreakOutTask task = new BreakOutTask();
        task.start = mod.getPlayer().getBlockPos();
        return task.chooseDir(mod) != null;
    }

    private Direction chooseDir(AltoClef mod) {
        Direction[] dirs = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
        for (int k = 0; k < 4; k++) {
            Direction d = dirs[(k + offset) % 4];
            BlockPos feet = start.offset(d);
            BlockPos head = start.up().offset(d);
            if (!breakable(mod, feet) || !breakable(mod, head) || !safeExit(mod, feet)) continue;
            if (mod.getWorld().getBlockState(feet.offset(d)).isAir()
                    && mod.getWorld().getBlockState(head.offset(d)).isAir()) {
                return d;
            }
        }
        for (int k = 0; k < 4; k++) {
            Direction d = dirs[(k + offset) % 4];
            if (breakable(mod, start.offset(d)) && breakable(mod, start.up().offset(d)) && safeExit(mod, start.offset(d))) return d;
        }
        return null;
    }

    @Override
    protected void onStart() {
        AltoClef mod = AltoClef.getInstance();
        ClientPlayerEntity player = mod.getPlayer();
        since = System.currentTimeMillis();
        finished = false;
        walking = false;
        index = 0;
        targets.clear();
        start = player.getBlockPos();
        mod.getClientBaritone().getPathingBehavior().cancelEverything();
        mod.getInputControls().release(Input.SNEAK);
        mod.getInputControls().release(Input.MOVE_BACK);
        mod.getInputControls().release(Input.MOVE_FORWARD);
        dir = chooseDir(mod);
        if (dir != null) {
            targets.add(start.offset(dir));
            targets.add(start.up().offset(dir));
        }
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        ClientPlayerEntity player = mod.getPlayer();
        if (finished) return null;
        if (dir == null || System.currentTimeMillis() - since > MAX_MS) {
            finished = true;
            return null;
        }
        if (!walking) {
            if (index >= targets.size()) {
                walking = true;
                mod.getClientBaritone().getInputOverrideHandler().setInputForceState(Input.CLICK_LEFT, false);
                return null;
            }
            BlockPos target = targets.get(index);
            if (mod.getWorld().getBlockState(target).isAir()) {
                index++;
                return null;
            }
            Optional<Rotation> reach = LookHelper.getReach(target);
            if (reach.isEmpty()) {
                index++;
                return null;
            }
            LookHelper.lookAt(reach.get());
            mod.getClientBaritone().getPathingBehavior().cancelEverything();
            mod.getClientBaritone().getInputOverrideHandler().setInputForceState(Input.CLICK_LEFT, true);
            return null;
        }
        // Beide Bloecke sind weg: hinausgehen.
        Vec3d look = new Vec3d(player.getX() + dir.getOffsetX() * 3.0, player.getEyeY(),
                player.getZ() + dir.getOffsetZ() * 3.0);
        LookHelper.lookAt(mod, look);
        mod.getInputControls().hold(Input.MOVE_FORWARD);
        if (!player.getBlockPos().equals(start)) {
            finished = true;
        }
        return null;
    }

    @Override
    protected void onStop(Task interruptTask) {
        AltoClef mod = AltoClef.getInstance();
        mod.getClientBaritone().getInputOverrideHandler().setInputForceState(Input.CLICK_LEFT, false);
        mod.getInputControls().release(Input.MOVE_FORWARD);
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof BreakOutTask task && task.offset == offset;
    }

    @Override
    protected String toDebugString() {
        return "Breaking out";
    }
}
