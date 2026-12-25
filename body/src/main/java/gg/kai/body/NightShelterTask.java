package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.decide.Night;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * U9.2: nachts draussen ohne Bett - einmauern, bis es hell wird, und dann wieder heraus.
 * Die Mauer sind vier Seiten, zwei hoch; gesetzt wird direkt am Spieler (Placement, wie RetreatTask U2.2).
 * Der Labortest ist U9.2.
 */
public class NightShelterTask extends Task {
    /** So viele Bloecke braucht eine Mauer um sich herum. */
    public static final int WALL_BLOCKS = 8;

    private enum Phase { WALL, WAIT, OUT }

    private static final long MAX_MS = 600_000;   // eine Nacht dauert 10 Minuten

    private Phase phase = Phase.WALL;
    private final List<BlockPos> wall = new ArrayList<>();
    private final Set<BlockPos> blocked = new HashSet<>();
    private BlockPos center;
    private BlockPos lastAir;
    private int airTries;
    private long since;
    private long nextTry;
    private boolean finished;

    @Override
    protected void onStart() {
        since = System.currentTimeMillis();
    }

    private void computeWall(AltoClef mod) {
        wall.clear();
        center = mod.getPlayer().getBlockPos();
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos pos = center.add(d[0], dy, d[1]);
                if (mod.getWorld().getBlockState(pos).isAir()) wall.add(pos);
            }
        }
    }

    private static boolean day(AltoClef mod) {
        return !Night.isNight(mod.getWorld().getTimeOfDay(), mod.getWorld().isThundering());
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (finished) return null;
        if (System.currentTimeMillis() - since > MAX_MS) {
            finished = true;
            return null;
        }
        if (center == null) {
            // In die Mitte des Blocks ruecken, sonst haengt die Wand am eigenen Koerper.
            BlockPos c = mod.getPlayer().getBlockPos();
            mod.getPlayer().setVelocity(Vec3d.ZERO);
            mod.getPlayer().setPosition(c.getX() + 0.5, mod.getPlayer().getY(), c.getZ() + 0.5);
            computeWall(mod);
            blocked.clear();
            lastAir = null;
            airTries = 0;
            nextTry = 0;
            if (wall.isEmpty()) phase = Phase.WAIT;
            return null;
        }
        return switch (phase) {
            case WALL -> {
                if (!mod.getPlayer().getBlockPos().equals(center)) computeWall(mod);
                BlockPos air = null;
                for (BlockPos pos : wall) {
                    if (!blocked.contains(pos) && mod.getWorld().getBlockState(pos).isAir()) {
                        air = pos;
                        break;
                    }
                }
                if (air == null) {
                    phase = Phase.WAIT;
                    yield null;
                }
                if (StorageHelper.getNumberOfThrowawayBlocks(mod) == 0) {
                    // Nichts mehr zum Einmauern: offen stehen lassen kann er nicht, also Schluss.
                    finished = true;
                    yield null;
                }
                if (!air.equals(lastAir)) {
                    lastAir = air;
                    airTries = 0;
                }
                if (System.currentTimeMillis() >= nextTry) {
                    airTries++;
                    if (airTries > 6 || !Placement.placeAt(mod, air)) {
                        blocked.add(air);
                        lastAir = null;
                        yield null;
                    }
                    nextTry = System.currentTimeMillis() + 250;
                }
                setDebugState("Mauere " + air.toShortString());
                yield null;
            }
            case WAIT -> {
                setDebugState("Warte auf den Morgen, Leben " + mod.getPlayer().getHealth());
                if (day(mod)) phase = Phase.OUT;
                yield null;
            }
            case OUT -> {
                for (BlockPos pos : wall) {
                    BlockState state = mod.getWorld().getBlockState(pos);
                    if (!state.isAir() && state.isSolidBlock(mod.getWorld(), pos)) {
                        if (!BuildGuard.mayBreak(mod, pos)) continue;
                        yield new DestroyBlockTask(pos);
                    }
                }
                finished = true;
                yield null;
            }
        };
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
        return other instanceof NightShelterTask;
    }

    @Override
    protected String toDebugString() {
        return "Einmauern fuer die Nacht";
    }
}
