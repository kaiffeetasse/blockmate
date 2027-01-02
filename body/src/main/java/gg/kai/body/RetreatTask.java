package gg.kai.body;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasks.movement.RunAwayFromHostilesTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import adris.altoclef.util.helpers.StorageHelper;
import adris.altoclef.util.slots.Slot;
import baritone.api.utils.input.Input;
import gg.kai.body.decide.Lava;
import gg.kai.body.decide.Retreat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.ZoglinEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** U2.2: erst weg von den Gegnern, dann einmauern, heilen und wieder heraus. U2.6: im Nahkampf-Schwarm hoch statt mauern. */
public class RetreatTask extends Task {
    private enum Phase { FLEE, UP, TOP, WALL, HEAL, OUT, DONE }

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
    private static final long UP_MS = 10_000;   // drei Spruenge dauern 2 s, Treffer werfen ihn herunter
    private static final long TOP_MS = 60_000;
    private long upSince;
    private double ground;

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

    /** Schlaegt nur zu, wer auf gleicher Hoehe steht? Spinnen klettern, Schleime springen, Endermen sind zu gross. */
    private static boolean melee(LivingEntity mob) {
        return mob instanceof ZombieEntity && !(mob instanceof DrownedEntity) || mob instanceof WitherSkeletonEntity
                || mob instanceof HoglinEntity || mob instanceof ZoglinEntity
                || mob instanceof AbstractPiglinEntity && !mob.getMainHandStack().isOf(Items.CROSSBOW);
    }

    private static List<LivingEntity> close(AltoClef mod) {
        return mod.getEntityTracker().getHostiles().stream()
                .filter(mob -> mob != null && mob.isAlive() && mob.distanceTo(mod.getPlayer()) <= Retreat.NEAR).toList();
    }

    /** Ein so grosser Schwarm, dass er sofort hoch muss, auch unverletzt. */
    public static boolean crowd(AltoClef mod) {
        return Retreat.crowd((int) close(mod).stream().filter(RetreatTask::melee).count()) && shouldGoUp(mod);
    }

    private static boolean shouldGoUp(AltoClef mod) {
        List<LivingEntity> close = close(mod);
        int melee = (int) close.stream().filter(RetreatTask::melee).count();
        BlockPos feet = mod.getPlayer().getBlockPos();
        int room = 0;
        while (room < Retreat.HEIGHT + 2 && mod.getWorld().getBlockState(feet.up(room)).isAir()) room++;
        return Retreat.up(melee, close.size() - melee, StorageHelper.getNumberOfThrowawayBlocks(mod), room);
    }

    /** Springen und unter sich bauen, bis ihn keiner mehr erreicht. */
    private void climb(AltoClef mod) {
        ClientPlayerEntity player = mod.getPlayer();
        mod.getInputControls().hold(Input.JUMP);
        if (player.isOnGround()) {
            ground = player.getY();
            BlockPos feet = player.getBlockPos();
            player.setPosition(feet.getX() + 0.5, player.getY(), feet.getZ() + 0.5);
        } else if (player.getY() >= ground + 1) {
            placeAt(mod, BlockPos.ofFloored(player.getX(), ground, player.getZ()));
        }
    }

    private static double above(AltoClef mod) {
        return mod.getPlayer().getY() - close(mod).stream().mapToDouble(LivingEntity::getY).max().orElse(Double.NEGATIVE_INFINITY);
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
                if (upSince == 0 && shouldGoUp(mod)) {
                    upSince = System.currentTimeMillis();
                    ground = mod.getPlayer().getY();
                    mod.getClientBaritone().getPathingBehavior().forceCancel();
                    mod.log("[retreat] Schwarm - baut sich hoch");
                    phase = Phase.UP;
                    yield null;
                }
                double nearest = Math.sqrt(nearest(mod));
                if (!canWall && nearest > Retreat.FAR) {
                    // U2.7: weit genug weg und nichts zum Mauern: weitermachen statt auf der Stelle fliehen.
                    finished = true;
                    yield null;
                }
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
            case UP -> {
                setDebugState("Hoch ueber den Schwarm");
                if (mod.getPlayer().isOnGround() && above(mod) >= Retreat.HEIGHT) {
                    mod.getInputControls().release(Input.JUMP);
                    healSince = System.currentTimeMillis();
                    phase = Phase.TOP;
                } else if (System.currentTimeMillis() - upSince > UP_MS) {
                    mod.getInputControls().release(Input.JUMP);
                    phase = Phase.FLEE;
                } else {
                    climb(mod);
                }
                yield null;
            }
            case TOP -> {
                setDebugState("Oben, Leben " + mod.getPlayer().getHealth());
                boolean quiet = close(mod).isEmpty() && mod.getPlayer().getHealth() >= HEALED;
                if (quiet || System.currentTimeMillis() - healSince > TOP_MS) finished = true;
                else if (above(mod) < Retreat.HEIGHT - 1) {
                    upSince = 0;
                    phase = Phase.FLEE;
                }
                yield null;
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
        if (phase == Phase.UP) AltoClef.getInstance().getInputControls().release(Input.JUMP);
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
        return phase == Phase.HEAL || phase == Phase.OUT || phase == Phase.TOP;
    }

    /** U2.6: Er baut gerade: die Hand gehoert den Bloecken, nicht Schwert und Schild. */
    public boolean isBuilding() {
        return phase == Phase.UP || phase == Phase.WALL;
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
