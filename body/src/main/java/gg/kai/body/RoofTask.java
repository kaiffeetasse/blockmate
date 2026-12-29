package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.control.KillAura;
import adris.altoclef.tasks.movement.GetToBlockTask;
import adris.altoclef.tasks.resources.KillEndermanTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.decide.Roof;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * U13.3: unter ein 2 hohes 3x3 Dach (vorhandenes oder selbst gesetztes) und dem wuetenden Enderman in die Beine
 * schlagen. Nichts wird abgebaut und er ist nicht eingemauert; das Dach bleibt stehen. Labortest U13.3.
 */
public class RoofTask extends Task {
    /** So weit geht er zu einem vorhandenen Dach. */
    private static final int LOOK = 6;
    private static final double REACH = 3.0;
    /** Er ist weg (tot, beruhigt, wegteleportiert). */
    private static final long GONE_MS = 3_000;
    /** So lange ohne Treffer: er kommt nicht heran (oder das Dach wird nicht fertig). */
    private static final long NO_HIT_MS = 20_000;
    private static final long PAUSE_MS = 30_000;
    /** Solange nach einem Treffer ist der Enderman unverwundbar, ein Schlag stiesse ihn nicht zurueck. */
    private static final long PUSH_MS = 500;
    private static long pausedUntil;

    private final BlockPos spot;
    private long seen;
    private long progress;
    private long pushed;
    private boolean finished;

    private RoofTask(BlockPos spot) {
        this.spot = spot;
        seen = progress = System.currentTimeMillis();
    }

    /** @return die Aufgabe, wenn jetzt ein Dach hilft, sonst null. */
    public static RoofTask consider(AltoClef mod) {
        if (System.currentTimeMillis() < pausedUntil) return null;
        EndermanEntity enderman = angry(mod);
        if (enderman == null) return null;
        double distance = enderman.distanceTo(mod.getPlayer());
        if (distance > Roof.NEAR) return null;
        boolean otherCloser = mod.getWorld().getPlayers().stream().anyMatch(other -> other != mod.getPlayer()
                && !other.isSpectator() && other.squaredDistanceTo(enderman) < distance * distance);
        boolean hunting = mod.getUserTaskChain().getTasks().stream().anyMatch(task -> task instanceof KillEndermanTask);
        BlockPos feet = mod.getPlayer().getBlockPos();
        BlockPos existing = existingRoof(mod, feet);
        List<BlockPos> plan = plan(mod, feet, enderman);
        return switch (Roof.choose(distance, otherCloser, hunting, existing != null,
                plan == null ? -1 : plan.size(), StorageHelper.getNumberOfThrowawayBlocks(mod))) {
            case NONE -> null;
            case USE -> new RoofTask(existing != null ? existing : feet);
            case BUILD -> new RoofTask(feet);
        };
    }

    private static EndermanEntity angry(AltoClef mod) {
        PlayerEntity player = mod.getPlayer();
        EndermanEntity nearest = null;
        for (EndermanEntity enderman : mod.getEntityTracker().getTrackedEntities(EndermanEntity.class)) {
            if (enderman.isAlive() && enderman.isAngry()
                    && (nearest == null || enderman.squaredDistanceTo(player) < nearest.squaredDistanceTo(player))) {
                nearest = enderman;
            }
        }
        return nearest;
    }

    private static boolean air(AltoClef mod, BlockPos pos) {
        return mod.getWorld().getBlockState(pos).isAir();
    }

    private static boolean solid(AltoClef mod, BlockPos pos) {
        return mod.getWorld().getBlockState(pos).isSolidBlock(mod.getWorld(), pos);
    }

    private static boolean canStand(AltoClef mod, BlockPos feet) {
        return solid(mod, feet.down()) && !mod.getWorld().getBlockState(feet).blocksMovement()
                && !mod.getWorld().getBlockState(feet.up()).blocksMovement()
                && mod.getWorld().getFluidState(feet).isEmpty();
    }

    private static BlockPos existingRoof(AltoClef mod, BlockPos from) {
        BlockPos best = null;
        for (BlockPos pos : BlockPos.iterate(from.add(-LOOK, -1, -LOOK), from.add(LOOK, 1, LOOK))) {
            if (canStand(mod, pos) && (best == null || pos.getSquaredDistance(from) < best.getSquaredDistance(from))
                    && BlockPos.stream(pos.add(-1, 2, -1), pos.add(1, 2, 1)).allMatch(roof -> solid(mod, roof))) {
                best = pos.toImmutable();
            }
        }
        return best;
    }

    /** Was hier noch zu setzen ist, in Baureihenfolge; null: kein Platz. */
    private static List<BlockPos> plan(AltoClef mod, BlockPos feet, EndermanEntity enderman) {
        if (!canStand(mod, feet)) return null;
        List<BlockPos> missing = new ArrayList<>();
        boolean held = false;
        for (BlockPos pos : BlockPos.iterate(feet.add(-1, 2, -1), feet.add(1, 2, 1))) {
            if (air(mod, pos)) missing.add(pos.toImmutable());
            else if (solid(mod, pos)) held = true;
            else return null;
        }
        if (held || missing.isEmpty()) return missing;
        // Freies Feld: die Mitte braucht einen Pfeiler. Auf der Seite, die dem Enderman abgewandt ist.
        BlockPos side = null;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            BlockPos base = feet.add(d[0], 0, d[1]);
            if (solid(mod, base.down()) && (air(mod, base) || solid(mod, base))
                    && (air(mod, base.up()) || solid(mod, base.up()))
                    && (side == null || enderman.squaredDistanceTo(Vec3d.ofCenter(base))
                    > enderman.squaredDistanceTo(Vec3d.ofCenter(side)))) {
                side = base;
            }
        }
        if (side == null) return null;
        List<BlockPos> column = new ArrayList<>();
        if (air(mod, side)) column.add(side);
        if (air(mod, side.up())) column.add(side.up());
        missing.addAll(0, column);
        return missing;
    }

    @Override
    protected void onStart() {
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        long now = System.currentTimeMillis();
        EndermanEntity enderman = angry(mod);
        if (enderman != null && enderman.distanceTo(mod.getPlayer()) <= Roof.NEAR) seen = now;
        if (now - seen > GONE_MS) finished = true;
        if (now - progress > NO_HIT_MS) {
            pausedUntil = now + PAUSE_MS;
            finished = true;
        }
        if (finished || enderman == null) return null;
        if (!mod.getPlayer().getBlockPos().equals(spot)) return new GetToBlockTask(spot);
        // In die Mitte: am Rand des Blocks reicht der Enderman ihn noch.
        Vec3d at = mod.getPlayer().getPos();
        if (Math.abs(at.x - spot.getX() - 0.5) > 0.1 || Math.abs(at.z - spot.getZ() - 0.5) > 0.1) {
            mod.getPlayer().setVelocity(Vec3d.ZERO);
            mod.getPlayer().setPosition(spot.getX() + 0.5, at.y, spot.getZ() + 0.5);
        }
        List<BlockPos> plan = plan(mod, spot, enderman);
        if (plan == null) {
            finished = true;
            return null;
        }
        // Steht er schon mit darunter: erst hinausstossen (das geht auch ohne aufgeladenen Schlag), dann schliessen.
        double x = enderman.getX() - spot.getX() - 0.5;
        double z = enderman.getZ() - spot.getZ() - 0.5;
        if (!plan.isEmpty() && Roof.inside(x, z) && now - pushed >= PUSH_MS && hit(mod, enderman)) {
            pushed = now;
            return null;
        }
        for (BlockPos pos : plan) {
            // Je Tick ein Block, der an etwas Festem haengen kann.
            if (Roof.mayPlace(pos.getX() - spot.getX(), pos.getZ() - spot.getZ(), x, z)
                    && Arrays.stream(Direction.values()).anyMatch(d -> solid(mod, pos.offset(d)))) {
                setDebugState("Dach " + pos.toShortString());
                Placement.placeAt(mod, pos);
                return null;
            }
        }
        setDebugState("Unter dem Dach, Enderman " + Math.round(enderman.distanceTo(mod.getPlayer())));
        KillAura.equipWeapon(mod);
        if (mod.getPlayer().getAttackCooldownProgress(0) >= 1) hit(mod, enderman);
        else lookAtLegs(mod, enderman);
        return null;
    }

    private boolean hit(AltoClef mod, EndermanEntity enderman) {
        lookAtLegs(mod, enderman);
        if (enderman.getBoundingBox().squaredMagnitude(mod.getPlayer().getEyePos()) > REACH * REACH) return false;
        mod.getControllerExtras().attack(enderman);
        progress = System.currentTimeMillis();
        return true;
    }

    /** Immer auf die Beine: schaut er zum Kopf, bleibt der Enderman stehen (er wird angestarrt) oder teleportiert. */
    private static void lookAtLegs(AltoClef mod, EndermanEntity enderman) {
        LookHelper.lookAt(mod, new Vec3d(enderman.getX(), enderman.getY() + 0.8, enderman.getZ()));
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
        return this == other; // wie RetreatTask
    }

    @Override
    protected String toDebugString() {
        return "Unter einem Dach gegen den Enderman";
    }
}
