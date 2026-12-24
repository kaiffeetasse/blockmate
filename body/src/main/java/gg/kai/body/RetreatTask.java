package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasks.movement.RunAwayFromHostilesTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import adris.altoclef.util.helpers.StorageHelper;
import adris.altoclef.util.slots.Slot;
import gg.kai.body.decide.Lava;
import gg.kai.body.decide.Retreat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** U2.2: erst weg von den Gegnern, dann einmauern, heilen und wieder heraus. */
public class RetreatTask extends Task {
    private enum Phase { FLEE, WALL, HEAL, OUT, DONE }

    private static final double SAFE = 16;      // so weit weg, dass Zeit zum Mauern bleibt
    private static final float HEALED = 12;     // ueber LOW (10), mit Abstand
    private static final long MAX_MS = 150_000;
    private static final int WALL_BLOCKS = 8;   // vier Seiten, zwei hoch

    private Phase phase = Phase.FLEE;
    private final List<BlockPos> wall = new ArrayList<>();
    private final Set<BlockPos> blocked = new HashSet<>();
    private BlockPos center;
    private BlockPos lastAir;
    private int airTries;
    private long since;
    private long healSince;
    private long nextTry;
    private boolean finished;

    @Override
    protected void onStart() {
        if (since == 0) since = System.currentTimeMillis();
    }

    private static double nearest(AltoClef mod) {
        double best = Double.MAX_VALUE;
        for (LivingEntity mob : mod.getEntityTracker().getHostiles()) {
            if (mob == null || !mob.isAlive()) continue;
            best = Math.min(best, mob.squaredDistanceTo(mod.getPlayer()));
        }
        return best;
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

    /** U4.2: Die erste Richtung, in die er LOOK Schritte weit sicher laufen kann, sonst {@link Lava#NONE}. */
    private static int landDirection(AltoClef mod) {
        BlockPos feet = mod.getPlayer().getBlockPos();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[][] ground = new int[4][Lava.LOOK];
        boolean[][] beside = new boolean[4][Lava.LOOK];
        for (int d = 0; d < 4; d++) {
            for (int i = 0; i < Lava.LOOK; i++) {
                BlockPos step = new BlockPos(feet.getX() + dirs[d][0] * (i + 1), feet.getY(), feet.getZ() + dirs[d][1] * (i + 1));
                ground[d][i] = groundAt(mod, step);
                beside[d][i] = lavaBeside(mod, step, dirs[d][0], dirs[d][1]);
            }
        }
        return Lava.pick(ground, beside);
    }

    /** Boden unter einem Schritt: fest und begehbar, Lava oder Loch. */
    private static int groundAt(AltoClef mod, BlockPos step) {
        BlockState feet = mod.getWorld().getBlockState(step);
        if (feet.isOf(Blocks.LAVA)) return Lava.LAVA;
        if (feet.blocksMovement()) return Lava.HOLE;
        BlockPos below = step.down();
        BlockState floor = mod.getWorld().getBlockState(below);
        if (floor.isOf(Blocks.LAVA)) return Lava.LAVA;
        return floor.isSolidBlock(mod.getWorld(), below) ? Lava.SOLID : Lava.HOLE;
    }

    /** Links oder rechts neben dem Schritt liegt Lava: dort rutscht er hinein. */
    private static boolean lavaBeside(AltoClef mod, BlockPos step, int dx, int dz) {
        for (int s = -1; s <= 1; s += 2) {
            BlockPos side = new BlockPos(step.getX() - dz * s, step.getY() - 1, step.getZ() + dx * s);
            if (mod.getWorld().getBlockState(side).isOf(Blocks.LAVA)) return true;
        }
        return false;
    }

    /** Einen Block direkt neben den Spieler setzen, ohne dass er dafuer laeuft. */
    private boolean placeAt(AltoClef mod, BlockPos pos) {
        return Placement.placeAt(mod, pos);
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        if (finished) return null;
        if (System.currentTimeMillis() - since > MAX_MS) {
            finished = true;
            return null;
        }
        return switch (phase) {
            case FLEE -> {
                boolean canWall = StorageHelper.getNumberOfThrowawayBlocks(mod) >= WALL_BLOCKS;
                if (!canWall && mod.getPlayer().getHealth() > Retreat.LOW) {
                    finished = true;
                    yield null;
                }
                double nearest = Math.sqrt(nearest(mod));
                boolean land = Lava.mayFlee(landDirection(mod));
                if (canWall && (nearest > SAFE || !land || Retreat.wallNow(mod.getPlayer().getHealth(), nearest,
                        System.currentTimeMillis() - since))) {
                    // In die Mitte des Blocks ruecken, sonst haengt die Wand am eigenen Koerper.
                    BlockPos c = mod.getPlayer().getBlockPos();
                    mod.getPlayer().setVelocity(Vec3d.ZERO);
                    mod.getPlayer().setPosition(c.getX() + 0.5, mod.getPlayer().getY(), c.getZ() + 0.5);
                    computeWall(mod);
                    blocked.clear();
                    lastAir = null;
                    airTries = 0;
                    healSince = System.currentTimeMillis();
                    nextTry = 0;
                    phase = wall.isEmpty() ? Phase.HEAL : Phase.WALL;
                    yield null;
                }
                if (!land) {
                    // U4.2: Insel in einem Lavasee, es gibt keinen Weg. Weglaufen lief in die Lava (1 von 8),
                    // also bleibt er stehen und die Verteidigung kaempft.
                    finished = true;
                    yield null;
                }
                setDebugState("Weg von den Gegnern");
                yield new RunAwayFromHostilesTask(SAFE + 8, true);
            }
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
                    phase = Phase.HEAL;
                    healSince = System.currentTimeMillis();
                    yield null;
                }
                if (!air.equals(lastAir)) {
                    lastAir = air;
                    airTries = 0;
                }
                if (System.currentTimeMillis() >= nextTry) {
                    airTries++;
                    if (airTries > 6 || !placeAt(mod, air)) {
                        blocked.add(air);
                        lastAir = null;
                        yield null;
                    }
                    nextTry = System.currentTimeMillis() + 250;
                }
                setDebugState("Mauere " + air.toShortString());
                yield null;
            }
            case HEAL -> {
                float health = mod.getPlayer().getHealth();
                if (health >= HEALED || System.currentTimeMillis() - healSince > 60_000) {
                    phase = Phase.OUT;
                }
                setDebugState("Heilen, Leben " + health);
                yield null;
            }
            case OUT -> {
                if (Retreat.startOver(mod.getPlayer().getHealth(), mod.getEntityTracker().getHostiles().size())) {
                    finished = true;
                    yield null;
                }
                for (BlockPos pos : wall) {
                    BlockState state = mod.getWorld().getBlockState(pos);
                    if (!state.isAir() && state.isSolidBlock(mod.getWorld(), pos)) {
                        if (!BuildGuard.mayBreak(mod, pos)) continue;
                        yield new DestroyBlockTask(pos);
                    }
                }
                phase = Phase.DONE;
                finished = true;
                yield null;
            }
            case DONE -> null;
        };
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    /**
     * Hinter der Mauer: jetzt darf er in Ruhe essen und heilen. Auch beim Abbauen: das wartet, bis er satt ist,
     * und das Essen wuerde sonst auf das Ende des Rueckzugs warten.
     */
    public boolean isWalled() {
        return phase == Phase.HEAL || phase == Phase.OUT;
    }

    @Override
    protected boolean isEqual(Task other) {
        return this == other; // sonst behaelt die Verteidigung den alten, fertigen Rueckzug und der neue laeuft nie
    }

    @Override
    protected String toDebugString() {
        return "Einmauern und heilen";
    }
}
