package adris.altoclef.tasks.resources;

import adris.altoclef.AltoClef;
import adris.altoclef.TaskCatalogue;
import adris.altoclef.tasks.construction.DestroyBlockTask;
import adris.altoclef.tasks.construction.PlaceBlockTask;
import adris.altoclef.tasks.movement.GetToBlockTask;
import adris.altoclef.tasks.movement.GetToXZTask;
import adris.altoclef.tasks.movement.PickupDroppedItemTask;
import adris.altoclef.tasksystem.Task;
import adris.altoclef.util.helpers.LookHelper;
import adris.altoclef.Debug;
import gg.kai.body.Behaviour;
import gg.kai.body.BuildGuard;
import gg.kai.body.Forester;
import gg.kai.body.decide.Forest;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * B4: setzt an jeden Stumpf, den er gefaellt hat, einen Setzling. Fehlt einer, holt er ihn aus dem Laub.
 * Laub bricht er nur, wo er hinlangt: erst was am Boden liegt, dann was in Reichweite haengt, dann geht er zum
 * naechsten Stumpf, denn dort haengt die Krone noch. Erst wenn nirgends mehr Laub erreichbar ist, sucht AltoClef.
 */
public class ReplantTask extends Task {
    /** So weit sammelt er heruntergefallene Setzlinge auf. */
    private static final double DROPS = 24;
    private static final int REACH = 5;
    /** Stuempfe und Kronen, unter denen er schon stand und nichts mehr erreichte. */
    private final Set<BlockPos> tried = new HashSet<>();
    /** So lange versucht er es an einem Stamm. Laufen und unter den Stamm stellen gehoert dazu. */
    private static final long PATIENCE_MS = 30_000;
    private final Map<BlockPos, Long> since = new HashMap<>();
    private final Set<BlockPos> given = new HashSet<>();
    /** Ohne Laubbrechen wartet er so lange, bis das Laub zerfallen ist. */
    private static final long DECAY_MS = 150_000;
    /** Stuempfe, fuer die es keinen Setzling gab. */
    private final Set<BlockPos> without = new HashSet<>();

    @Override
    protected void onStart() {
        tried.clear();
        without.clear();
    }

    private Map<BlockPos, Item> open(AltoClef mod) {
        Map<BlockPos, Item> open = new HashMap<>(Forester.open(mod.getWorld(), mod.getPlayer().getPos()));
        open.keySet().removeAll(without);
        return open;
    }

    @Override
    protected Task onTick() {
        AltoClef mod = AltoClef.getInstance();
        Vec3d me = mod.getPlayer().getPos();
        Map<BlockPos, Item> open = open(mod);
        var next = open.entrySet().stream().min(Comparator.comparingDouble(e -> e.getKey().getSquaredDistance(me)));
        if (next.isEmpty()) return null;
        BlockPos pos = next.get().getKey();
        Item sapling = next.get().getValue();
        // Erst den Baum fertig faellen: keine Staemme in der Luft, und erst dann zerfaellt das Laub.
        for (BlockPos log : Behaviour.wholeTrees ? Forester.rest(mod.getWorld(), pos) : List.<BlockPos>of()) {
            if (given.contains(log) || !BuildGuard.mayBreak(mod, log)) continue;
            if (System.currentTimeMillis() - since.computeIfAbsent(log, p -> System.currentTimeMillis()) > PATIENCE_MS) {
                Debug.logMessage("Komme nicht an den Stamm bei " + log.toShortString());
                given.add(log);
                continue;
            }
            setDebugState("Faellt den Rest bei " + log.toShortString());
            return new DestroyBlockTask(log);
        }
        if (mod.getItemStorage().hasItem(sapling)) {
            setDebugState("Pflanzt bei " + pos.toShortString() + ", noch " + open.size());
            return new PlaceBlockTask(pos, Block.getBlockFromItem(sapling));
        }
        String name = Registries.ITEM.getId(sapling).getPath();
        var drop = mod.getEntityTracker().getClosestItemDrop(d -> Forester.crown(d) == null, sapling);
        if (drop.isPresent() && drop.get().getPos().isInRange(me, DROPS)) {
            setDebugState("Hebt " + name + " auf");
            return new PickupDroppedItemTask(sapling, mod.getItemStorage().getItemCount(sapling) + 1).skipCrowns();
        }
        if (!Behaviour.leaves) {
            // Aus den Einstellungen: kein Laub brechen. Ohne Stamm zerfaellt es von selbst und laesst Setzlinge fallen.
            if (hasLeaves(mod, pos, sapling) && System.currentTimeMillis()
                    - since.computeIfAbsent(pos, p -> System.currentTimeMillis()) < DECAY_MS) {
                setDebugState("Wartet, bis das Laub bei " + pos.toShortString() + " faellt");
                return null;
            }
            Debug.logMessage("Kein " + name + " fuer " + pos.toShortString());
            without.add(pos);
            return null;
        }
        // Liegt einer oben in der Krone, kommt er nicht hin: das Laub darunter brechen, dann faellt er herunter.
        Optional<BlockPos> crown = mod.getEntityTracker().getClosestItemDrop(d -> Forester.crown(d) != null
                && !tried.contains(Forester.crown(d)) && d.getPos().isInRange(me, DROPS), sapling).map(Forester::crown);
        if (crown.isPresent() && LookHelper.getReach(crown.get()).isPresent()) {
            setDebugState("Holt " + name + " aus der Krone");
            return new DestroyBlockTask(crown.get());
        }
        Optional<BlockPos> leaf = leafInReach(mod, sapling);
        if (leaf.isPresent()) {
            setDebugState("Bricht Laub bei " + leaf.get().toShortString() + " fuer " + name);
            return new DestroyBlockTask(leaf.get());
        }
        if (crown.isPresent()) {
            if (mod.getPlayer().getBlockPos().getX() == crown.get().getX() && mod.getPlayer().getBlockPos().getZ() == crown.get().getZ()) {
                tried.add(crown.get());
            } else {
                setDebugState("Geht unter " + name + " in der Krone");
                return new GetToXZTask(crown.get().getX(), crown.get().getZ());
            }
        }
        var stump = open.keySet().stream().filter(p -> !tried.contains(p))
                .min(Comparator.comparingDouble(p -> p.getSquaredDistance(me)));
        if (stump.isPresent()) {
            if (stump.get().isWithinDistance(me, 1.5)) {
                tried.add(stump.get());
            } else {
                setDebugState("Geht unter die Krone bei " + stump.get().toShortString());
                return new GetToBlockTask(stump.get());
            }
        }
        setDebugState("Holt " + name + " fuer " + pos.toShortString());
        return TaskCatalogue.getItemTask(sapling, 1);
    }

    private static boolean hasLeaves(AltoClef mod, BlockPos stump, Item sapling) {
        String leaves = Forest.leaves(Registries.ITEM.getId(sapling).getPath());
        if (leaves == null) return false;
        Block block = Registries.BLOCK.get(Identifier.ofVanilla(leaves));
        return BlockPos.stream(stump.add(-4, 0, -4), stump.add(4, 12, 4)).anyMatch(p -> mod.getWorld().getBlockState(p).isOf(block));
    }

    /** Das naechste passende Laub, das er von hier aus trifft, ohne zu laufen. */
    private static Optional<BlockPos> leafInReach(AltoClef mod, Item sapling) {
        String leaves = Forest.leaves(Registries.ITEM.getId(sapling).getPath());
        if (leaves == null) return Optional.empty();
        Block block = Registries.BLOCK.get(Identifier.ofVanilla(leaves));
        BlockPos at = mod.getPlayer().getBlockPos();
        Vec3d eye = mod.getPlayer().getEyePos();
        return BlockPos.stream(at.add(-REACH, -2, -REACH), at.add(REACH, REACH + 1, REACH))
                .filter(p -> mod.getWorld().getBlockState(p).isOf(block))
                .map(BlockPos::toImmutable)
                .sorted(Comparator.comparingDouble(p -> p.toCenterPos().squaredDistanceTo(eye)))
                .filter(p -> LookHelper.getReach(p).isPresent())
                .findFirst();
    }

    @Override
    protected void onStop(Task interruptTask) {
    }

    @Override
    public boolean isFinished() {
        return AltoClef.inGame() && open(AltoClef.getInstance()).isEmpty();
    }

    @Override
    protected boolean isEqual(Task other) {
        return other instanceof ReplantTask;
    }

    @Override
    protected String toDebugString() {
        return "Pflanzt nach";
    }
}
