package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import adris.altoclef.util.helpers.StorageHelper;
import baritone.api.utils.input.Input;
import gg.kai.body.decide.Dive;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * E8.6: Zum Meeresgrund sinken, sich eingraben und das Loch ueber dem Kopf zumachen. Der Rest des Wassers laeuft ab,
 * danach graebt Baritone trocken weiter.
 * shortcut: Liegt unter ihm Lava, taucht er nicht. Eine andere Stelle suchen, wenn das in einem Lauf vorkommt.
 */
public class DiveTask extends Task {
    private static final long MAX_MS = 60_000L;
    private static final long RETRY_MS = 250L;

    private static long pathingAt;
    private static long askedAt;
    private static DiveTask running;

    private BlockPos column;
    private long since;
    private long nextTry;
    private boolean finished;

    /** Findet die Wegsuche zu einem Ziel unter dem Meeresgrund nichts? Jeden Tick fragen, sie misst die Zeit ohne Weg. */
    public static boolean needed(AltoClef mod, BlockPos goal) {
        long now = System.currentTimeMillis();
        ClientPlayerEntity player = mod.getPlayer();
        if (!player.isTouchingWater() || mod.getClientBaritone().getPathingBehavior().isPathing() || now - askedAt > 1_000L) pathingAt = now;
        askedAt = now;
        if (now - pathingAt < Dive.NO_PATH_MS) return false;
        BlockPos feet = player.getBlockPos();
        int water = 0;
        while (wet(mod, feet.down(water + 1))) water++;
        for (int down = 1; down <= 6; down++) {
            if (mod.getWorld().getFluidState(feet.down(water + down)).isIn(FluidTags.LAVA)) return false;
        }
        return StorageHelper.getNumberOfThrowawayBlocks(mod) > 0
                && Dive.start(water, feet.getY() - goal.getY(), Math.hypot(feet.getX() - goal.getX(), feet.getZ() - goal.getZ()),
                now - pathingAt, player.getHealth(), player.getAir() >= player.getMaxAir());
    }

    /** Solange er taucht, zieht ihn die Hilfe gegen das Ertrinken nicht nach oben. */
    public static boolean holdsBreath() {
        return running != null && running.isActive() && !running.finished;
    }

    private static boolean wet(AltoClef mod, BlockPos pos) {
        return mod.getWorld().getFluidState(pos).isIn(FluidTags.WATER);
    }

    /** Neben und unter ihm kein Wasser, und ueber dem Kopf eine Wand, an die der Deckel passt. */
    private static boolean canSeal(AltoClef mod, BlockPos feet) {
        if (wet(mod, feet.down())) return false;
        boolean wall = false;
        for (Direction d : Direction.Type.HORIZONTAL) {
            for (int up = 0; up <= 2; up++) {
                if (wet(mod, feet.up(up).offset(d))) return false;
            }
            BlockPos beside = feet.up(2).offset(d);
            wall |= mod.getWorld().getBlockState(beside).isSolidBlock(mod.getWorld(), beside);
        }
        return wall;
    }

    @Override
    protected void onStart() {
        AltoClef mod = AltoClef.getInstance();
        running = this;
        finished = false;
        column = mod.getPlayer().getBlockPos();
        since = System.currentTimeMillis();
        nextTry = 0;
        mod.getClientBaritone().getPathingBehavior().forceCancel();
        mod.log("[dive] Kein Weg unter das Meer - taucht bei " + column.toShortString());
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        ClientPlayerEntity player = mod.getPlayer();
        BlockPos feet = player.getBlockPos();
        long now = System.currentTimeMillis();
        if (finished || !player.isTouchingWater() || now - since > MAX_MS || Dive.surface(player.getHealth(), player.getAir() <= 0)) {
            finished = true;
            return null;
        }
        mod.getInputControls().release(Input.JUMP);
        BlockPos lid = feet.up(2);
        BlockState above = mod.getWorld().getBlockState(lid);
        if (above.isSolidBlock(mod.getWorld(), lid)) {
            setDebugState("Wartet, bis das Wasser abgelaufen ist");
            dig(mod, false);
            return null;
        }
        if (canSeal(mod, feet)) {
            setDebugState("Macht das Loch ueber sich zu");
            dig(mod, false);
            if (now >= nextTry) {
                nextTry = now + RETRY_MS;
                Placement.placeAt(mod, lid);
            }
            return null;
        }
        // Mittig bleiben, sonst passt er nicht in sein eigenes Loch.
        Vec3d middle = Vec3d.ofBottomCenter(new BlockPos(column.getX(), feet.getY(), column.getZ()));
        boolean centred = Math.hypot(player.getX() - middle.x, player.getZ() - middle.z) < 0.15;
        BlockPos below = new BlockPos(column.getX(), feet.getY() - 1, column.getZ());
        if (!centred) {
            setDebugState("Haelt die Mitte");
            dig(mod, false);
            LookHelper.lookAt(mod, middle.add(0, player.getStandingEyeHeight(), 0));
            mod.getInputControls().hold(Input.MOVE_FORWARD);
            return null;
        }
        mod.getInputControls().release(Input.MOVE_FORWARD);
        mod.getInputControls().hold(Input.SNEAK);
        boolean solid = !wet(mod, below) && !mod.getWorld().getBlockState(below).isAir();
        setDebugState(solid ? "Graebt sich in den Meeresgrund" : "Sinkt");
        if (solid && mod.getWorld().getBlockState(below).isOf(Blocks.BEDROCK)) {
            finished = true;
            return null;
        }
        if (solid) LookHelper.lookAt(mod, Vec3d.ofCenter(below));
        dig(mod, solid);
        return null;
    }

    /** Die passende Hacke oder Schaufel nimmt PlayerInteractionFixChain. */
    private static void dig(AltoClef mod, boolean on) {
        mod.getClientBaritone().getInputOverrideHandler().setInputForceState(Input.CLICK_LEFT, on);
    }

    @Override
    protected void onStop(Task interruptTask) {
        AltoClef mod = AltoClef.getInstance();
        dig(mod, false);
        mod.getInputControls().release(Input.SNEAK);
        mod.getInputControls().release(Input.MOVE_FORWARD);
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof DiveTask;
    }

    @Override
    protected String toDebugString() {
        return "Diving to the sea floor";
    }
}
