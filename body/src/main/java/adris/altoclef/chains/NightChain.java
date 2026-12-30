package adris.altoclef.chains;

import adris.altoclef.AltoClef;
import adris.altoclef.tasks.misc.SleepThroughNightTask;
import adris.altoclef.tasks.movement.IdleTask;
import adris.altoclef.tasks.resources.KillEndermanTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.tasksystem.TaskRunner;
import adris.altoclef.util.helpers.StorageHelper;
import gg.kai.body.NightShelterTask;
import gg.kai.body.decide.Night;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/**
 * U9.2: Die Nacht-Entscheidung aus U9.1 wird ausgefuehrt. Ist es Nacht oder Gewitter und er ist draussen,
 * schlaeft er in einem Bett, sonst mauert er sich mit Bloecken ein; unter der Erde arbeitet er weiter.
 * Ohne laufenden Auftrag (Leerlauf) oder wenn ein Gegner nah ist, bleibt er raus: dann ist die
 * Verteidigung (MobDefenseChain) dran, sonst stoert es jede Labor-Szene bei Nacht.
 * Der Labortest ist U9.2; nachts auf Endermenjagd bleibt er draussen (E7.1).
 */
public class NightChain extends SingleTaskChain {
    private static final float PRIORITY = 52;
    /** So nah ist ein Gegner: dann wehrt er sich (MobDefenseChain), statt ruhig zu mauern. */
    private static final double SAFE_TO_WALL = 12;
    /** Nach einem Rueckzug (U2.2) laeuft die Aufgabe erst weiter, bevor er sich wieder einmauert. */
    private static final long AFTER_DEFENSE_MS = 30_000L;

    /** U9.4: run-35 versuchte acht Minuten lang, ein unerreichbares Bett zu benutzen. */
    private static final long BED_TRY_MS = 45_000L;

    private long defenseSeenMs;
    private long bedTrySince;
    /** Bis zum Morgen gibt es dann kein Bett mehr. */
    private boolean bedUseless;

    private static final Block[] BEDS = {Blocks.WHITE_BED, Blocks.ORANGE_BED, Blocks.MAGENTA_BED,
            Blocks.LIGHT_BLUE_BED, Blocks.YELLOW_BED, Blocks.LIME_BED, Blocks.PINK_BED, Blocks.GRAY_BED,
            Blocks.LIGHT_GRAY_BED, Blocks.CYAN_BED, Blocks.PURPLE_BED, Blocks.BLUE_BED, Blocks.BROWN_BED,
            Blocks.GREEN_BED, Blocks.RED_BED, Blocks.BLACK_BED};

    public NightChain(TaskRunner runner) {
        super(runner);
    }

    @Override
    public String getName() {
        return "Night Guard";
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    protected void onTaskFinish(AltoClef mod) {
    }

    @Override
    public float getPriority() {
        if (!AltoClef.inGame()) return Float.NEGATIVE_INFINITY;
        AltoClef mod = AltoClef.getInstance();
        if (!Night.isNight(mod.getWorld().getTimeOfDay(), mod.getWorld().isThundering())) bedUseless = false;
        if (getCurrentTask() != null) {
            long now = System.currentTimeMillis();
            if (mod.getPlayer().isSleeping()) bedTrySince = now;
            boolean noUse = getCurrentTask() instanceof SleepThroughNightTask && now - bedTrySince > BED_TRY_MS;
            if (noUse) bedUseless = true;
            if (!noUse && !getCurrentTask().isFinished()) return PRIORITY;
            setTask(null);
            return Float.NEGATIVE_INFINITY;
        }
        UserTaskChain user = mod.getUserTaskChain();
        Task userTask = user.getCurrentTask();
        if (!user.isActive() || userTask == null || user.isRunningIdleTask() || userTask instanceof IdleTask) {
            return Float.NEGATIVE_INFINITY;
        }
        if (enemyNear(mod)) return Float.NEGATIVE_INFINITY;   // dann ist die Verteidigung dran, nicht die Mauer
        if (mod.getMobDefenseChain().isDefending()) {
            defenseSeenMs = System.currentTimeMillis();
            return Float.NEGATIVE_INFINITY;
        }
        if (System.currentTimeMillis() - defenseSeenMs < AFTER_DEFENSE_MS) return Float.NEGATIVE_INFINITY;

        World world = mod.getWorld();
        BlockPos pos = mod.getPlayer().getBlockPos();
        boolean underground = pos.getY() < world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ());
        boolean overworld = world.getRegistryKey() == World.OVERWORLD;
        boolean bed = Night.bedWorks(overworld, !bedUseless && hasBed(mod));
        boolean blocks = StorageHelper.getNumberOfThrowawayBlocks(mod) >= NightShelterTask.WALL_BLOCKS;
        // userTask extra: vor dem ersten Tick des Auftrags ist getTasks() noch leer.
        boolean nightHunt = (userTask instanceof KillEndermanTask
                || user.getTasks().stream().anyMatch(task -> task instanceof KillEndermanTask))
                && mod.getEntityTracker().entityFound(EndermanEntity.class);
        Night.Choice choice = Night.choose(world.getTimeOfDay(), world.isThundering(), underground, bed, blocks,
                nightHunt);
        return switch (choice) {
            case SLEEP -> {
                bedTrySince = System.currentTimeMillis();
                setTask(new SleepThroughNightTask());
                yield PRIORITY;
            }
            case WALL_IN -> {
                setTask(new NightShelterTask());
                yield PRIORITY;
            }
            case KEEP_WORKING -> Float.NEGATIVE_INFINITY;
        };
    }

    private static boolean enemyNear(AltoClef mod) {
        try {
            for (LivingEntity mob : mod.getEntityTracker().getHostiles()) {
                if (mob != null && mob.isAlive()
                        && mob.squaredDistanceTo(mod.getPlayer()) <= SAFE_TO_WALL * SAFE_TO_WALL) return true;
            }
        } catch (Exception ignored) {
            // Welt wird gerade geladen
        }
        return false;
    }

    private static boolean hasBed(AltoClef mod) {
        if (mod.getBlockScanner().anyFound(BEDS)) return true;
        for (ItemStack stack : mod.getItemStorage().getItemStacksPlayerInventory(true)) {
            if (!stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).getPath().endsWith("_bed")) return true;
        }
        return false;
    }
}
